package com.exoticworlds.core.world.shape;

import java.util.List;

import com.exoticworlds.core.fold.WorldFold;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record ShapeKind<S extends ShapeModel>(Class<S> modelType, int wireId, String savedKey, Codec<S> codec,
        StreamCodec<ByteBuf, S> streamCodec, List<Class<? extends WorldFold>> foldTypes) {
    public static final String UNKEYED = "";

    <T> DataResult<T> encode(ShapeModel shape, DynamicOps<T> ops, T prefix) {
        return codec.encode(modelType.cast(shape), ops, prefix);
    }

    <T> DataResult<Pair<ShapeModel, T>> decode(DynamicOps<T> ops, T input) {
        return codec.decode(ops, input).map(read -> read.<ShapeModel>mapFirst(shape -> shape));
    }

    void write(ByteBuf buffer, ShapeModel shape) {
        streamCodec.encode(buffer, modelType.cast(shape));
    }

    ShapeModel read(ByteBuf buffer) {
        return streamCodec.decode(buffer);
    }
}
