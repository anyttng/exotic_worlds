package com.exoticworlds.engine.gen.structure;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

public final class StructureStarts {
    public static @Nullable StructureStart reload(StructureStart start, StructurePieceSerializationContext context, long seed) {
        return StructureStart.load(context, start.createTag(context, start.getChunkPos()), seed, start.getStructure());
    }

    private StructureStarts() {
    }
}
