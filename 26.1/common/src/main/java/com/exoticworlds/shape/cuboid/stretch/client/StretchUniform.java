package com.exoticworlds.shape.cuboid.stretch.client;

import java.nio.ByteBuffer;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;

import net.minecraft.client.renderer.DynamicUniformStorage;

public final class StretchUniform {
    private static @Nullable DynamicUniformStorage<Data> storage;
    private static @Nullable GpuBufferSlice written;

    private record Data(StretchValues values) implements DynamicUniformStorage.DynamicUniform {
        @Override
        public void write(ByteBuffer buffer) {
            StretchBlock.write(buffer, this.values);
        }
    }

    static void write(StretchValues values) {
        if (storage == null) {
            storage = new DynamicUniformStorage<>(StretchBlock.LABEL, StretchBlock.SIZE_BYTES, 1);
        } else {
            storage.endFrame();
        }

        written = storage.writeUniform(new Data(values));
    }

    public static void bind(RenderPass renderPass) {
        if (CuboidStretch.isActive() && written != null) {
            renderPass.setUniform(StretchBlock.NAME, written);
        }
    }

    private StretchUniform() {
    }
}
