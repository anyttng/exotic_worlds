package com.exoticworlds.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.uber.nullaway.annotations.Initializer;

import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomMoveTargetGoal")
public class PhantomMoveTargetGoalMixin {
    @Unique
    private Phantom exotic_worlds$phantom;

    @Initializer
    @Inject(method = "<init>(Lnet/minecraft/world/entity/monster/Phantom;)V", at = @At("TAIL"))
    private void exotic_worlds$capturePhantom(Phantom phantom, CallbackInfo ci) {
        this.exotic_worlds$phantom = phantom;
    }

    @ModifyExpressionValue(
            method = "touchingTarget",
            at = @At(value = "FIELD",
                    target = InjectionTargets.PHANTOM_MOVE_TARGET_POINT,
                    opcode = Opcodes.GETFIELD))
    private Vec3 exotic_worlds$arrivalPointThroughSeam(Vec3 moveTargetPoint) {
        return SeamSteering.nearestCopy(this.exotic_worlds$phantom, moveTargetPoint);
    }
}
