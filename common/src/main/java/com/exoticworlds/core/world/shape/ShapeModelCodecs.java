package com.exoticworlds.core.world.shape;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.codec.StreamCodec;

final class ShapeModelCodecs {
    static final Codec<ShapeModel> CODEC = new ByKind();

    static final StreamCodec<ByteBuf, ShapeModel> STREAM_CODEC = StreamCodec.of(
            ShapeModelCodecs::write,
            ShapeModelCodecs::read);

    private static void write(ByteBuf buffer, ShapeModel shape) {
        ShapeKind<?> kind = shape.getKind();
        if (!ShapeKinds.isRegistered(kind)) {
            throw new EncoderException(unregistered(shape));
        }

        buffer.writeByte(kind.wireId());
        kind.write(buffer, shape);
    }

    private static ShapeModel read(ByteBuf buffer) {
        int id = buffer.readByte();
        ShapeKind<?> kind = ShapeKinds.ofWireId(id);
        if (kind == null) {
            throw new DecoderException("Not a shape model id: " + id);
        }

        return kind.read(buffer);
    }

    private static String unregistered(ShapeModel shape) {
        return "The kind of " + shape + " is not registered, so nothing could read it back";
    }

    private record ByKind() implements Codec<ShapeModel> {
        @Override
        public <T> DataResult<T> encode(ShapeModel input, DynamicOps<T> ops, T prefix) {
            ShapeKind<?> kind = input.getKind();
            return ShapeKinds.isRegistered(kind)
                    ? kind.encode(input, ops, prefix)
                    : DataResult.error(() -> unregistered(input));
        }

        @Override
        public <T> DataResult<Pair<ShapeModel, T>> decode(DynamicOps<T> ops, T input) {
            ShapeKind<?> kind = ShapeKinds.ofSaved(ops, input);
            return kind != null
                    ? kind.decode(ops, input)
                    : DataResult.error(() -> "No registered shape kind reads " + input);
        }
    }

    private ShapeModelCodecs() {
    }
}
