package com.exoticworlds.compat.arsnouveau;

public final class ArsNouveauPackets {
    public static void register() {
        if (ArsNouveauMod.isAdmitted()) {
            PlacementPacketRewriters.register();
            EffectPacketRewriters.register();
            EmitterPacketRewriters.register();
        }
    }

    private ArsNouveauPackets() {
    }
}
