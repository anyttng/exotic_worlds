package com.exoticworlds.core.world.shape;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

public interface ShapeModel {
    Codec<ShapeModel> CODEC = ShapeModelCodecs.CODEC;

    StreamCodec<ByteBuf, ShapeModel> STREAM_CODEC = ShapeModelCodecs.STREAM_CODEC;

    ShapeKind<?> getKind();

    WorldFold createFold(ShapeOptions options);

    DataResult<ShapeModel> verifyFoldable();

    DataResult<ShapeModel> verifyGeneratable();

    boolean isWrapped();

    boolean canDeriveDimensions();

    @Nullable ShapeModel deriveDimension(DerivedDimension dimension);

    List<Integer> getNetherScales();

    ShapeReport getReport();
}
