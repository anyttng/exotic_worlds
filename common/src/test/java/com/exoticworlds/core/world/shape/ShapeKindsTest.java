package com.exoticworlds.core.world.shape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.StartupRegistrations;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.codec.StreamCodec;

class ShapeKindsTest {
    private static final int UNREGISTERED_ID = 100;

    private record Unregistered() implements ShapeModel {
        private static final ShapeKind<Unregistered> KIND = new ShapeKind<>(Unregistered.class, UNREGISTERED_ID,
                "unregistered", Codec.INT.xmap(id -> new Unregistered(), shape -> UNREGISTERED_ID),
                StreamCodec.unit(new Unregistered()), List.of());

        @Override
        public ShapeKind<?> getKind() {
            return KIND;
        }

        @Override
        public WorldFold createFold(ShapeOptions options) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataResult<ShapeModel> verifyFoldable() {
            return DataResult.success(this);
        }

        @Override
        public DataResult<ShapeModel> verifyGeneratable() {
            return DataResult.success(this);
        }

        @Override
        public boolean isWrapped() {
            return false;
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
            throw new UnsupportedOperationException();
        }
    }

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void aShapeOfAnUnregisteredKindIsNeverWritten() {
        assertTrue(ShapeModel.CODEC.encodeStart(JsonOps.INSTANCE, new Unregistered()).isError());

        ByteBuf buffer = Unpooled.buffer();
        assertThrows(EncoderException.class, () -> ShapeModel.STREAM_CODEC.encode(buffer, new Unregistered()));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void aKindIsRegisteredOnce() {
        assertThrows(IllegalStateException.class, () -> ShapeKinds.register(FlatShape.KIND));
    }

    @Test
    void anUnknownWireIdIsRefusedByNumber() {
        ByteBuf buffer = Unpooled.buffer().writeByte(UNREGISTERED_ID);

        DecoderException refusal =
                assertThrows(DecoderException.class, () -> ShapeModel.STREAM_CODEC.decode(buffer));
        assertTrue(refusal.getMessage().contains(Integer.toString(UNREGISTERED_ID)), refusal.getMessage());
    }

    @Test
    void aCuboidStoredWithoutAnIdStaysUnrecognized() {
        assertEquals(Optional.empty(),
                new CarriedShape(null, new CuboidShape(16, 24, 40), ShapeOptions.DEFAULT).findShapeId());
    }
}
