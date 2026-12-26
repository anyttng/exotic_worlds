package com.exoticworlds.compat.distanthorizons;

public final class DhInjectionTargets {
    // The one jar carries both loaders' chunk wrapper; its NeoForge build is renamed apart rather than shared.
    public static final String CHUNK_WRAPPER_NEOFORGE =
            "com.seibel.distanthorizons.common.wrappers.chunk.ChunkWrapper_neoforge";
    public static final String CHUNK_WRAPPER = "com.seibel.distanthorizons.common.wrappers.chunk.ChunkWrapper";
    public static final String ROUGH_STRUCTURE = "com.seibel.distanthorizons.common.wrappers.worldGeneration."
            + "roughSurface.structures.DhRoughStructure";
    public static final String ROUGH_STRUCTURE_NEOFORGE = ROUGH_STRUCTURE + "_neoforge";
    public static final String ROUGH_STRUCTURE_GENERATOR = "com.seibel.distanthorizons.common.wrappers."
            + "worldGeneration.roughSurface.structures.DhRoughStructureGenerator";
    public static final String ROUGH_STRUCTURE_GENERATOR_NEOFORGE = ROUGH_STRUCTURE_GENERATOR + "_neoforge";

    private DhInjectionTargets() {
    }
}
