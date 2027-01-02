package com.exoticworlds.shape.cuboid.model;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeKind;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record CuboidShape(int aChunks, int bChunks, int cChunks) implements ShapeModel {
    private static final int WIRE_ID = 1;
    private static final String KEY = "cuboid";
    public static final String A_CHUNKS_KEY = "a_chunks";
    public static final String B_CHUNKS_KEY = "b_chunks";
    public static final String C_CHUNKS_KEY = "c_chunks";

    public static final Codec<CuboidShape> CODEC = RecordCodecBuilder.<CuboidShape>create(
            instance -> instance.group(
                    Codec.INT.fieldOf(A_CHUNKS_KEY).forGetter(CuboidShape::aChunks),
                    Codec.INT.fieldOf(B_CHUNKS_KEY).forGetter(CuboidShape::bChunks),
                    Codec.INT.fieldOf(C_CHUNKS_KEY).forGetter(CuboidShape::cChunks)
            ).apply(instance, instance.stable(CuboidShape::new)))
            .fieldOf(KEY)
            .codec();

    public static final StreamCodec<ByteBuf, CuboidShape> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CuboidShape::aChunks,
            ByteBufCodecs.VAR_INT, CuboidShape::bChunks,
            ByteBufCodecs.VAR_INT, CuboidShape::cChunks,
            CuboidShape::new);

    public static final ShapeKind<CuboidShape> KIND = new ShapeKind<>(CuboidShape.class, WIRE_ID, KEY,
            CODEC, STREAM_CODEC, List.of(CuboidFold.class));

    @Override
    public ShapeKind<CuboidShape> getKind() {
        return KIND;
    }

    @Override
    public WorldFold createFold(ShapeOptions options) {
        return new CuboidFold(atlas(), options);
    }

    @Override
    public DataResult<ShapeModel> verifyFoldable() {
        return DataResult.success(this);
    }

    @Override
    public DataResult<ShapeModel> verifyGeneratable() {
        return narrowEdge(this.aChunks, A_CHUNKS_KEY)
                .or(() -> narrowEdge(this.bChunks, B_CHUNKS_KEY))
                .or(() -> narrowEdge(this.cChunks, C_CHUNKS_KEY))
                .<DataResult<ShapeModel>>map(reason -> DataResult.error(() -> reason))
                .orElseGet(() -> DataResult.success(this));
    }

    @Override
    public boolean isWrapped() {
        return true;
    }

    @Override
    public boolean canDeriveDimensions() {
        return false;
    }

    @Override
    public @Nullable ShapeModel deriveDimension(DerivedDimension dimension) {
        return null;
    }

    @Override
    public List<Integer> getNetherScales() {
        return List.of();
    }

    @Override
    public ShapeReport getReport() {
        return new CuboidShapeReport(this);
    }

    private static Optional<String> narrowEdge(int edgeChunks, String key) {
        if (edgeChunks >= WorldLoopSizes.MIN_WIDTH_CHUNKS) {
            return Optional.empty();
        }

        return Optional.of("A cuboid whose " + key + " edge is " + WorldLoopSizes.describe(edgeChunks)
                + " is under the " + WorldLoopSizes.describe(WorldLoopSizes.MIN_WIDTH_CHUNKS) + " a cuboid edge needs");
    }

    public CuboidAtlas atlas() {
        return CuboidAtlas.of(this.aChunks, this.bChunks, this.cChunks,
                -(this.aChunks / 2) - this.cChunks,
                -(this.bChunks / 2) - this.cChunks);
    }
}
