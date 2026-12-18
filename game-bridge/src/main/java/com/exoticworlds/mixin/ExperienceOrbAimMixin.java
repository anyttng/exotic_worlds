package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamAim;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;

@Mixin(ExperienceOrb.class)
public class ExperienceOrbAimMixin {
    @ModifyVariable(method = InjectionTargets.EXPERIENCE_ORB_FOLLOW_PLAYER, at = @At("STORE"))
    private Vec3 exotic_worlds$followDeltaThroughSeam(Vec3 delta) {
        return SeamAim.foldDelta((ExperienceOrb) (Object) this, delta);
    }
}
