package com.exoticworlds.compat.railways;

import org.slf4j.Logger;

import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;
import com.mojang.logging.LogUtils;

public class RailwaysMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CONFIG = "exotic_worlds.compat.railways.mixins.json";
    private static final String RAILWAYS_PACKAGE = "com/railwayteam/railways/";
    private static final String STATION_LIMIT_MIXIN = "StationLimitPacketMixin";

    static final ModPresence RAILWAYS = ModPresence.gate(LOGGER, "[ew/railways-compat] gate railways_present")
            .probing("com/railwayteam/railways/multiloader/fabric/PacketSetImpl.class")
            .checking(CONFIG, mixin -> !mixin.equals(STATION_LIMIT_MIXIN))
            .modPackages(RAILWAYS_PACKAGE)
            .scanning(name -> true)
            .build();

    private static final ModPresence STATION_LIMIT =
            ModPresence.gate(LOGGER, "[ew/railways-compat] gate station_limit_present")
                    .probing("com/railwayteam/railways/util/packet/StationLimitPacket.class")
                    .checking(CONFIG, STATION_LIMIT_MIXIN::equals)
                    .modPackages(RAILWAYS_PACKAGE)
                    .scanning(name -> false)
                    .build();

    public RailwaysMixinPlugin() {
        super(RAILWAYS, STATION_LIMIT);
    }
}
