package com.exoticworlds.compat.embersatlas;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;

public class EmbersAtlasMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final ModPresence EMBERS_ATLAS = ModPresence.gate(LOGGER, "[ew/embers-compat] gate embersatlas_present")
            .probing("dev/tysontheember/embersatlas/map/MapWorld.class")
            .checking("exotic_worlds.compat.embersatlas.mixins.json")
            .modPackages("dev/tysontheember/embersatlas/")
            .build();

    public EmbersAtlasMixinPlugin() {
        super(EMBERS_ATLAS);
    }
}
