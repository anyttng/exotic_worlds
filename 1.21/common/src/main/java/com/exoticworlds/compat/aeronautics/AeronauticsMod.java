package com.exoticworlds.compat.aeronautics;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.sable.SableMod;
import com.exoticworlds.compat.sable.SableRopeFrame;

public final class AeronauticsMod {
    private static final String AERONAUTICS_PACKAGE = "dev/eriksonn/aeronautics/";

    static final ModPresence GATE = ModPresence.gate(LogUtils.getLogger(), "[ew/aeronautics-compat] gate aeronautics_present")
            .probing("dev/eriksonn/aeronautics/Aeronautics.class")
            .checking(AeronauticsMixinPlugin.CONFIG, AeronauticsMixinPlugin.AERONAUTICS_MIXINS::contains)
            .modPackages(AERONAUTICS_PACKAGE)
            .scanning(name -> false)
            .build();

    public static void register() {
        if (SimulatedMod.isAdmitted() && SableMod.isAdmitted()) {
            SableRopeFrame.register(SimulatedRopes::getStrands);
        }
    }

    private AeronauticsMod() {
    }
}
