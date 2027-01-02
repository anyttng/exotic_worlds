package com.exoticworlds.shape.flat;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.dimension.ShapeLogic;

import net.minecraft.core.Direction;

public abstract class LoopLogic implements ShapeLogic {

    @Override
    public final boolean canTakePresets() {
        return true;
    }

    @Override
    public final ShapeOptions withPreset(WorldLoopPresets preset, ShapeOptions options) {
        return this.withWidth(preset.getWidthChunks(), options);
    }

    protected abstract ShapeOptions withWidth(int widthChunks, ShapeOptions options);

    @Override
    public @Nullable ShapeModel derive(ShapeModel overworld, DerivedDimension dimension) {
        if (!dimension.isEndTerrain() || !(overworld instanceof FlatShape flat)) {
            return ShapeLogic.super.derive(overworld, dimension);
        }

        boolean isXLooped = flat.bounds().isLooped(Direction.Axis.X);
        boolean isZLooped = flat.bounds().isLooped(Direction.Axis.Z);
        if (isXLooped && isZLooped) {
            return FlatShape.unskewed(WorldLoopBounds.ofWidths(
                    endWidthChunks(flat, Direction.Axis.X), endWidthChunks(flat, Direction.Axis.Z)));
        }

        Direction.Axis looped = isXLooped ? Direction.Axis.X : Direction.Axis.Z;
        return FlatShape.unskewed(WorldLoopBounds.ofWidth(looped, endWidthChunks(flat, looped)));
    }

    private static int endWidthChunks(FlatShape overworld, Direction.Axis axis) {
        return WorldLoopSizes.endWidthChunksFor(overworld.bounds().getWidthChunks(axis));
    }
}
