package com.exoticworlds.compat.mapstitch;

import org.slf4j.Logger;

import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;
import com.mojang.logging.LogUtils;

public class MapStitchMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MAPSTITCH_PACKAGE = "me/pajic/mapstitch/";

    private static final ModPresence MAPSTITCH = ModPresence.gate(LOGGER, "[ew/mapstitch-compat] gate mapstitch_present")
            .probing("me/pajic/mapstitch/item/AtlasItem.class")
            .checking("exotic_worlds.compat.mapstitch.mixins.json")
            .modPackages(MAPSTITCH_PACKAGE)
            .build();

    public MapStitchMixinPlugin() {
        super(MAPSTITCH);
    }
}
