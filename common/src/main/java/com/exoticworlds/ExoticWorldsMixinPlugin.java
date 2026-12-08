package com.exoticworlds;

import com.exoticworlds.compat.gate.WithheldMixins;

public class ExoticWorldsMixinPlugin extends MixinGatePlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !WithheldMixins.isWithheld(ExoticWorldsMixinPlugin.class.getClassLoader(), mixinClassName);
    }
}
