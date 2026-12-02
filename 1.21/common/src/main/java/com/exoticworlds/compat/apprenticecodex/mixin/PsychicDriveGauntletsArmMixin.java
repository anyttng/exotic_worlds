package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.item.psychicdrivegauntlets.PsychicDriveGauntletsArm;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PsychicDriveGauntletsArm.class, remap = false)
public abstract class PsychicDriveGauntletsArmMixin {
    private static final String POSE_POSITION =
            "Ljp/aquafactory/apprenticecodex/item/psychicdrivegauntlets/PsychicDriveGauntletsPose;"
                    + "position(Lnet/minecraft/world/entity/player/Player;FZ)Lnet/minecraft/world/phys/Vec3;";

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = POSE_POSITION), require = 4)
    private Vec3 exotic_worlds$poseBesideLaunchFrame(Vec3 pose, @Local(argsOnly = true) Player owner) {
        return SeamRange.toward(owner, ((PsychicDriveGauntletsArm) (Object) this).position(), pose);
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "INVOKE", target = InjectionTargets.PLAYER_GET_EYE_POSITION))
    private Vec3 exotic_worlds$eyeBesideLaunchFrame(Vec3 eye, @Local(argsOnly = true) Player owner) {
        return SeamRange.toward(owner, ((PsychicDriveGauntletsArm) (Object) this).position(), eye);
    }
}
