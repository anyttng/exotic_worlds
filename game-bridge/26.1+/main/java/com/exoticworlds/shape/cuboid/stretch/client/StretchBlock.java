package com.exoticworlds.shape.cuboid.stretch.client;

import java.nio.ByteBuffer;

import com.exoticworlds.ExoticWorlds;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;

import net.minecraft.resources.Identifier;

final class StretchBlock {
    static final String NAME = "CuboidStretch";
    static final String LABEL = "Cuboid stretch";
    private static final int BLOCK_ALIGNMENT_BYTES = 16;
    static final int SIZE_BYTES =
            new Std140SizeCalculator().putVec2().putVec2().putVec2().putFloat().align(BLOCK_ALIGNMENT_BYTES).get();
    static final Identifier GAME_VERTEX_SHADER = Identifier.withDefaultNamespace("core/terrain");
    static final Identifier VERTEX_SHADER = Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, "core/cuboid_terrain");
    private static final String LOCATION_PREFIX = "cuboid_";

    static void write(ByteBuffer buffer, StretchValues values) {
        Std140Builder.intoBuffer(buffer)
                .putVec2((float) values.cameraFromVertex().x(), (float) values.cameraFromVertex().y())
                .putVec2((float) values.drawnCamera().x(), (float) values.drawnCamera().y())
                .putVec2((float) values.towardPlayer().x(), (float) values.towardPlayer().y())
                .putFloat(values.farWeight());
    }

    static Identifier locationOf(Identifier gamePipeline) {
        return Identifier.fromNamespaceAndPath(ExoticWorlds.MODID,
                LOCATION_PREFIX + gamePipeline.getPath().replace('/', '_'));
    }

    private StretchBlock() {
    }
}
