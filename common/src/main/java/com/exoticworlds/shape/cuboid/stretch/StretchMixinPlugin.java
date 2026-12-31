package com.exoticworlds.shape.cuboid.stretch;

import com.exoticworlds.MixinGatePlugin;
import com.exoticworlds.compat.gate.ModPresence;

public class StretchMixinPlugin extends MixinGatePlugin {
    private static final String SODIUM_CLASS = "net/caffeinemc/mods/sodium/client/SodiumClientMod.class";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !ModPresence.hasResource(SODIUM_CLASS);
    }
}
