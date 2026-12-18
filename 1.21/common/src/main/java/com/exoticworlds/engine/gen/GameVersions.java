package com.exoticworlds.engine.gen;

import net.minecraft.SharedConstants;

public final class GameVersions {
    public static String getName() {
        return SharedConstants.getCurrentVersion().getName();
    }

    private GameVersions() {
    }
}
