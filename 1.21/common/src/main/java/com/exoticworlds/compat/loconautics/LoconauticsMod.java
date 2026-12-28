package com.exoticworlds.compat.loconautics;

import com.exoticworlds.compat.sable.SableMod;
import com.exoticworlds.compat.sable.SableRopeFrame;

public final class LoconauticsMod {
    public static void register() {
        if (LoconauticsMixinPlugin.LOCONAUTICS.isAdmitted() && SableMod.isAdmitted()) {
            SableRopeFrame.register(LoconauticsRopes::getCables);
            SableRopeFrame.register(LoconauticsRopes::getHoses);
        }
    }

    private LoconauticsMod() {
    }
}
