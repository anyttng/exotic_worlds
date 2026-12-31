package com.exoticworlds.compat.railways;

import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;
import com.mojang.logging.LogUtils;

public class RailwaysMixinPlugin extends ModPresenceGatePlugin {
    static final ModPresence RAILWAYS = ModPresence.gate(LogUtils.getLogger(),
                    "[ew/railways-compat] gate railways_present")
            .probing("com/railwayteam/railways/multiloader/neoforge/CustomPayloadWrapper.class")
            .checking("exotic_worlds.compat.railways.mixins.json")
            .modPackages("com/railwayteam/railways/")
            .build();

    public RailwaysMixinPlugin() {
        super(RAILWAYS);
    }
}
