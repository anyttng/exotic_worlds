package com.exoticworlds.engine.net;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;

@SuppressWarnings("ArrayRecordComponent")
record ChunkDataParts(Map<Heightmap.Types, long[]> heightmaps, byte[] sections, List<BlockEntityRow> blockEntities) {
    record BlockEntityRow(byte packedXZ, short y, BlockEntityType<?> type, @Nullable CompoundTag tag) {
        BlockEntityRow withPackedXZ(byte turnedPackedXZ) {
            return new BlockEntityRow(turnedPackedXZ, y, type, tag);
        }
    }
}
