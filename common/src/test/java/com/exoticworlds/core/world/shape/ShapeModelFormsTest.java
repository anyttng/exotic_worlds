package com.exoticworlds.core.world.shape;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.StartupRegistrations;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Direction;

class ShapeModelFormsTest {
    private static final String LOOPED_JSON = "{\"min_chunk\":-16,\"max_chunk\":16}";
    private static final String LOOPED_WIRE = "01f0ffffff0f10";

    private static final List<Form> FORMS = List.of(
            new Form(ShapeFixtures.torus(32),
                    "{\"x\":" + LOOPED_JSON + ",\"z\":" + LOOPED_JSON + "}",
                    "00" + LOOPED_WIRE + LOOPED_WIRE + "0000"),
            new Form(ShapeFixtures.cylinder(Direction.Axis.X, 32),
                    "{\"x\":" + LOOPED_JSON + ",\"z\":{}}",
                    "00" + LOOPED_WIRE + "000000"),
            new Form(ShapeFixtures.latticeTorus(32, 32, 5),
                    "{\"x\":" + LOOPED_JSON + ",\"z\":" + LOOPED_JSON + ",\"skew_chunks\":5}",
                    "00" + LOOPED_WIRE + LOOPED_WIRE + "0500"),
            new Form(new CuboidShape(16, 24, 40),
                    "{\"cuboid\":{\"a_chunks\":16,\"b_chunks\":24,\"c_chunks\":40}}",
                    "01101828"));

    private record Form(ShapeModel shape, String saved, String wire) {
    }

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void everyShapeKeepsItsSavedForm() {
        for (Form form : FORMS) {
            assertEquals(JsonParser.parseString(form.saved()),
                    ShapeModel.CODEC.encodeStart(JsonOps.INSTANCE, form.shape()).getOrThrow());
            assertEquals(form.shape(),
                    ShapeModel.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(form.saved())).getOrThrow());
        }
    }

    @Test
    void everyShapeKeepsItsWireForm() {
        for (Form form : FORMS) {
            byte[] wire = HexFormat.of().parseHex(form.wire());

            ByteBuf written = Unpooled.buffer();
            ShapeModel.STREAM_CODEC.encode(written, form.shape());
            byte[] bytes = new byte[written.readableBytes()];
            written.readBytes(bytes);
            assertArrayEquals(wire, bytes, form.shape().toString());

            ByteBuf incoming = Unpooled.wrappedBuffer(wire);
            assertEquals(form.shape(), ShapeModel.STREAM_CODEC.decode(incoming));
            assertEquals(0, incoming.readableBytes(), form.shape().toString());
        }
    }
}
