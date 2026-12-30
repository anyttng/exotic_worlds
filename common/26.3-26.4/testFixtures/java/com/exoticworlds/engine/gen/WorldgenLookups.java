package com.exoticworlds.engine.gen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;

public final class WorldgenLookups {
    private WorldgenLookups() {
    }

    public static HolderLookup.Provider create() {
        return VanillaRegistries.createWorldLookup();
    }
}
