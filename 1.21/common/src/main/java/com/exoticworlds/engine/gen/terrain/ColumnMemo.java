package com.exoticworlds.engine.gen.terrain;

import java.util.Objects;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

public final class ColumnMemo implements DensityFunction {
    private final DensityFunction input;

    private final boolean isReadingAtHeightZero;

    private final int hash;

    private final ThreadLocal<Column> last = ThreadLocal.withInitial(Column::new);

    private ColumnMemo(DensityFunction input, boolean isReadingAtHeightZero) {
        this.input = input;
        this.isReadingAtHeightZero = isReadingAtHeightZero;
        this.hash = Objects.hash(input, isReadingAtHeightZero);
    }

    public static DensityFunction overColumnMarkers(DensityFunction density) {
        return density.mapAll(node -> node instanceof DensityFunctions.Marker marker
                && (marker.type() == DensityFunctions.Marker.Type.FlatCache
                        || marker.type() == DensityFunctions.Marker.Type.Cache2D)
                ? new ColumnMemo(marker.wrapped(), marker.type() == DensityFunctions.Marker.Type.FlatCache)
                : node);
    }

    @Override
    public double compute(FunctionContext context) {
        int blockX = context.blockX();
        int blockZ = context.blockZ();
        Column column = this.last.get();
        if (!column.isFilled || column.blockX != blockX || column.blockZ != blockZ) {
            column.value = this.input.compute(this.isReadingAtHeightZero
                    ? new SinglePointContext(blockX, 0, blockZ)
                    : context);
            column.blockX = blockX;
            column.blockZ = blockZ;
            column.isFilled = true;
        }

        return column.value;
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        provider.fillAllDirectly(values, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ColumnMemo(this.input.mapAll(visitor), this.isReadingAtHeightZero));
    }

    @Override
    public double minValue() {
        return this.input.minValue();
    }

    @Override
    public double maxValue() {
        return this.input.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("Calling .codec() on ColumnMemo");
    }

    @Override
    public boolean equals(Object other) {
        return this == other
                || (other instanceof ColumnMemo memo
                        && this.hash == memo.hash
                        && this.isReadingAtHeightZero == memo.isReadingAtHeightZero
                        && this.input.equals(memo.input));
    }

    @Override
    public int hashCode() {
        return this.hash;
    }

    private static final class Column {
        private boolean isFilled;

        private int blockX;

        private int blockZ;

        private double value;
    }
}
