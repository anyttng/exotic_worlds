package com.exoticworlds;

import java.util.Set;

import com.exoticworlds.compat.c2me.C2meAquifer;
import com.exoticworlds.compat.c2me.C2meNativeNoise;

public class ExoticWorldsMixinPlugin extends MixinGatePlugin {
    private static final String AQUIFER_SEAM_MIXIN = "com.exoticworlds.mixin.AquiferSeamMixin";

    private static final Set<String> C2ME_NATIVE_NOISE_MIXINS = Set.of(
            "com.exoticworlds.mixin.BlendedNoiseComputeMixin", "com.exoticworlds.mixin.NormalNoiseValueMixin");

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (AQUIFER_SEAM_MIXIN.equals(mixinClassName)) {
            return !C2meAquifer.isAquiferOptimized();
        }

        if (C2ME_NATIVE_NOISE_MIXINS.contains(mixinClassName)) {
            return !C2meNativeNoise.isOverwritingNoise();
        }

        return true;
    }
}
