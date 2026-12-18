package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FollowMobGoal;

@Mixin(FollowMobGoal.class)
public class FollowMobGoalMixin {
    @Shadow
    @Final
    private Mob mob;

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getX()D"))
    private double exotic_worlds$followedXThroughSeam(Mob read, Operation<Double> original) {
        return exotic_worlds$followedThroughSeam(read, Direction.Axis.X, original.call(read));
    }

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getZ()D"))
    private double exotic_worlds$followedZThroughSeam(Mob read, Operation<Double> original) {
        return exotic_worlds$followedThroughSeam(read, Direction.Axis.Z, original.call(read));
    }

    @Unique
    private double exotic_worlds$followedThroughSeam(Mob read, Direction.Axis axis, double coord) {
        return read == this.mob ? coord : SeamSteering.nearestCopy(this.mob, read.position().with(axis, coord)).get(axis);
    }
}
