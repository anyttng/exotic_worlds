package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.exoticworlds.compat.loconautics.RopeAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.lycoris.loconautics.content.hose.winch.HoseWinchBlockEntity;

import net.minecraft.world.phys.Vec3;

@Mixin(value = HoseWinchBlockEntity.class, remap = false)
public abstract class HoseWinchBlockEntityMixin {
    @Shadow
    protected abstract Vector3d winchWorld();

    @ModifyVariable(method = "spanTo", at = @At("HEAD"), argsOnly = true)
    private Vec3 exotic_worlds$farEndNearestToWinch(Vec3 farWorld) {
        return RailAnchors.nearestCopy(((HoseWinchBlockEntity) (Object) this).getLevel(), winchWorld(), farWorld);
    }

    @ModifyReturnValue(method = "nozzleWorld", at = @At("RETURN"))
    private Vector3d exotic_worlds$nozzleNearestToWinch(Vector3d nozzle) {
        return RopeAnchors.seatBeside(((HoseWinchBlockEntity) (Object) this).getLevel(), winchWorld(), nozzle);
    }

    @ModifyExpressionValue(method = "grabPayout", at = @At(value = "INVOKE",
            target = "Lcom/lycoris/loconautics/common/grab/GrabConstraint;goalFor("
                    + "Lnet/minecraft/world/entity/player/Player;)Lorg/joml/Vector3d;"))
    private Vector3d exotic_worlds$grabNearestToWinch(Vector3d goal) {
        return RopeAnchors.seatBeside(((HoseWinchBlockEntity) (Object) this).getLevel(), winchWorld(), goal);
    }
}
