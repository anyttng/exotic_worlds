package com.exoticworlds.compat.cobblemon;

public final class CobblemonPackets {
    public static void register() {
        if (CobblemonMixinPlugin.COBBLEMON.isAdmitted()) {
            EffectPacketRewriters.register();
        }
    }

    private CobblemonPackets() {
    }
}
