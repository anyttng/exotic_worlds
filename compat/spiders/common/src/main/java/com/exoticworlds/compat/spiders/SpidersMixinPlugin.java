package com.exoticworlds.compat.spiders;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;

public class SpidersMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SPIDERS_PACKAGE = "tcb/spiderstpo/";

    private static final ModPresence SPIDERS = ModPresence.gate(LOGGER, "[ew/spiders-compat] gate spiders_present")
            .probing("tcb/spiderstpo/common/entity/goal/BetterLeapAtTargetGoal.class")
            .checking("exotic_worlds.compat.spiders.mixins.json")
            .modPackages(SPIDERS_PACKAGE)
            .build();

    public SpidersMixinPlugin() {
        super(SPIDERS);
    }
}
