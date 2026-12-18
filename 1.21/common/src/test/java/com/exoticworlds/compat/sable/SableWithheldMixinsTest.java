package com.exoticworlds.compat.sable;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.gate.WithheldMixins;

class SableWithheldMixinsTest {
    private static final List<String> SABLE_CLAIMED_MIXINS = List.of(
            "com.exoticworlds.mixin.ParrotMixin",
            "com.exoticworlds.mixin.EuclideanGameEventListenerRegistryMixin",
            "com.exoticworlds.mixin.SignFacingMixin");

    private static final String CONDITION = "isInstalled";

    @Test
    void sableInstalledWithholdsTheFoldsItsOwnMixinsMergeInto() throws NoSuchMethodException {
        for (String mixin : SABLE_CLAIMED_MIXINS) {
            assertEquals(SableMod.class.getMethod(CONDITION),
                    WithheldMixins.findCondition(SableWithheldMixinsTest.class.getClassLoader(), mixin),
                    "Sable's own mixins merge into the method " + mixin + " wraps");
        }
    }
}
