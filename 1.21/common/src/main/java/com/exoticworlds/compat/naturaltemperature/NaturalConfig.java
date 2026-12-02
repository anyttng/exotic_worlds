package com.exoticworlds.compat.naturaltemperature;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.gate.ModPresence;

public interface NaturalConfig {
    int getGenerationMode();

    double getEquatorialDistance();

    double getEquatorOffset();

    boolean isLoopingWorld();

    double getWaveFrequency();

    @Nullable String getCustomModeId(int slot);

    static NaturalConfig getCurrent() {
        return Loaded.CONFIG;
    }

    final class Loaded {
        private static final String NEOFORGE_CONFIG = "com/naturaltemperature/Config.class";

        private static final NaturalConfig CONFIG = ModPresence.hasResource(NEOFORGE_CONFIG)
                ? new NeoForgeNaturalConfig()
                : new FabricNaturalConfig();

        private Loaded() {
        }
    }
}
