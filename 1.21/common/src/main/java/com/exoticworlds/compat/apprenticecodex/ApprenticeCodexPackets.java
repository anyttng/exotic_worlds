package com.exoticworlds.compat.apprenticecodex;

public final class ApprenticeCodexPackets {
    public static void register() {
        if (ApprenticeCodexMod.isAdmitted()) {
            BlockTargetPacketRewriters.register();
            EffectPacketRewriters.register();
            EntityDataRewriters.register();
            HighlightPacketRewriters.register();
            RemoteEyePacketRewriter.register();
        }
    }

    private ApprenticeCodexPackets() {
    }
}
