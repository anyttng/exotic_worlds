package com.exoticworlds.compat.apprenticecodex;

import com.exoticworlds.engine.seam.SeamRange;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class FirearmAimSeat {
    public static Vec3 besideWeapon(Entity weapon, Vec3 target) {
        return SeamRange.toward(weapon, weapon.position(), target);
    }

    private FirearmAimSeat() {
    }
}
