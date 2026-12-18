package com.exoticworlds.compat.immersiveportals;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.gate.WithheldMixins;

class ImmersivePortalsWithheldMixinsTest {
    private static final String TRACKED_ENTITY_MIXIN = "com.exoticworlds.mixin.TrackedEntityMixin";

    private static final String CONDITION = "isOverwritingEntityTracking";

    @Test
    void theEntityTrackingOverwriteWithholdsTheVanillaTrackingFold() throws NoSuchMethodException {
        assertEquals(ImmersivePortalsMod.class.getMethod(CONDITION),
                WithheldMixins.findCondition(ImmersivePortalsWithheldMixinsTest.class.getClassLoader(),
                        TRACKED_ENTITY_MIXIN),
                "Immersive Portals empties the method the vanilla tracking fold wraps");
    }
}
