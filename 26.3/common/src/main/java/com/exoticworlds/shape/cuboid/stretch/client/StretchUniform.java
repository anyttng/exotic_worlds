package com.exoticworlds.shape.cuboid.stretch.client;

import java.nio.ByteBuffer;

import org.jspecify.annotations.Nullable;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;

import net.minecraft.client.renderer.DynamicGpuDataStorage;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

public final class StretchUniform {
    private static @Nullable DynamicGpuDataStorageMapped<Data> storage;
    private static @Nullable GpuBufferSlice written;

    private record Data(StretchValues values) implements DynamicGpuDataStorage.DynamicGpuData {
        @Override
        public void write(ByteBuffer buffer) {
            StretchBlock.write(buffer, this.values);
        }
    }

    static void write(StretchValues values) {
        if (storage == null) {
            storage = new DynamicGpuDataStorageMapped<>(StretchBlock.LABEL, StretchBlock.SIZE_BYTES, GpuBuffer.USAGE_UNIFORM, 1);
        } else {
            storage.endFrame();
        }

        written = storage.writeData(new Data(values));
    }

    public static void bind(RenderPass renderPass) {
        if (CuboidStretch.isActive() && written != null) {
            renderPass.setUniform(StretchBlock.NAME, written);
        }
    }

    private StretchUniform() {
    }
}
