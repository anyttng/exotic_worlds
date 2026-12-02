package com.exoticworlds.compat.ironsspellbooks;

public final class IronsSpellbooksPackets {
    public static void register() {
        if (IronsSpellbooksMod.isAdmitted()) {
            ParticlePacketRewriters.register();
            CastDataPacketRewriters.register();
            ParticleOptionRewriters.register();
            EntityDataRewriters.register();
        }
    }

    private IronsSpellbooksPackets() {
    }
}
