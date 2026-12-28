package com.exoticworlds.compat.loconautics;

import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;
import com.mojang.logging.LogUtils;

public class LoconauticsMixinPlugin extends ModPresenceGatePlugin {
    static final ModPresence LOCONAUTICS = ModPresence.gate(LogUtils.getLogger(),
                    "[ew/loconautics-compat] gate loconautics_present")
            .probing("com/lycoris/loconautics/Loconautics.class")
            .checking("exotic_worlds.compat.loconautics.mixins.json")
            .modPackages("com/lycoris/loconautics/")
            .build();

    public LoconauticsMixinPlugin() {
        super(LOCONAUTICS);
    }
}
