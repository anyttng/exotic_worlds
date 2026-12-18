package com.exoticworlds.compat.scalablelux;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;

public class ScalableLuxMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String STARLIGHT_PACKAGE = "ca/spottedleaf/starlight/";
    private static final String C2ME_OVERWRITE_CLASS =
            "com/ishland/c2me/threading/lighting/mixin/scalablelux/MixinSchedulingUtil";
    private static final String C2ME_OVERWRITE_RESOURCE = C2ME_OVERWRITE_CLASS + ".class";

    private static final String SCHEDULING_LOCK_MIXIN = "SchedulingUtilLockMixin";
    private static final String SCHEDULING_C2ME_LOCK_MIXIN = "SchedulingUtilC2meLockMixin";
    private static final String SCHEDULING_TOKENS_MIXIN = "SchedulingUtilTokensMixin";

    private static final ModPresence SCALABLELUX = ModPresence.gate(LOGGER,
                    "[ew/scalablelux-compat] gate scalablelux_present")
            .probing("ca/spottedleaf/starlight/common/light/StarLightInterface.class")
            .checking("exotic_worlds.compat.scalablelux.mixins.json")
            .modPackages(STARLIGHT_PACKAGE)
            .withholding(SCHEDULING_LOCK_MIXIN, ScalableLuxMixinPlugin::isLockOwnedByC2me)
            .withholding(SCHEDULING_C2ME_LOCK_MIXIN, () -> !isLockOwnedByC2me())
            .bodyFrom(SCHEDULING_C2ME_LOCK_MIXIN, C2ME_OVERWRITE_CLASS)
            .bodyFrom(SCHEDULING_TOKENS_MIXIN, C2ME_OVERWRITE_CLASS)
            .build();

    public ScalableLuxMixinPlugin() {
        super(SCALABLELUX);
    }

    private static boolean isLockOwnedByC2me() {
        return ModPresence.hasResource(C2ME_OVERWRITE_RESOURCE);
    }
}
