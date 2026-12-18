package com.exoticworlds.compat.c2me;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.gate.WithheldMixins;

class C2meWithheldMixinsTest {
    private static final String AQUIFER_SEAM_MIXIN = "com.exoticworlds.mixin.AquiferSeamMixin";
    private static final List<String> NATIVE_NOISE_MIXINS = List.of(
            "com.exoticworlds.mixin.BlendedNoiseComputeMixin", "com.exoticworlds.mixin.NormalNoiseValueMixin");

    private static final String AQUIFER_CONDITION = "isAquiferOptimized";
    private static final String NATIVE_NOISE_CONDITION = "isOverwritingNoise";

    private static final ClassLoader CLASS_PATH = C2meWithheldMixinsTest.class.getClassLoader();

    @Test
    void theAquiferSwitchWithholdsTheVanillaAquiferFold() throws NoSuchMethodException {
        assertEquals(C2meAquifer.class.getMethod(AQUIFER_CONDITION),
                WithheldMixins.findCondition(CLASS_PATH, AQUIFER_SEAM_MIXIN),
                "C2ME's aquifer handler replaces the method the vanilla aquifer fold wraps");
    }

    @Test
    void theNativeNoiseSwitchWithholdsTheVanillaNoiseFolds() throws NoSuchMethodException {
        for (String mixin : NATIVE_NOISE_MIXINS) {
            assertEquals(C2meNativeNoise.class.getMethod(NATIVE_NOISE_CONDITION),
                    WithheldMixins.findCondition(CLASS_PATH, mixin),
                    "C2ME's native noise overwrites the method " + mixin + " wraps");
        }
    }
}
