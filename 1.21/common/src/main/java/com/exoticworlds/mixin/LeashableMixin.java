package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.phys.Vec3;

@Mixin(Leashable.class)
public interface LeashableMixin {
    @WrapMethod(method = "elasticRangeLeashBehaviour")
    private void exotic_worlds$elasticPullThroughSeam(Entity leashHolder, float leashDistanceBlocks, Operation<Void> original) {
        Entity leashed = (Entity) this;
        Vec3 holder = SeamSteering.nearestCopy(leashed, leashHolder.position());
        if (holder.x == leashHolder.getX() && holder.z == leashHolder.getZ()) {
            original.call(leashHolder, leashDistanceBlocks);
            return;
        }

        double pullX = (holder.x - leashed.getX()) / leashDistanceBlocks;
        double pullY = (leashHolder.getY() - leashed.getY()) / leashDistanceBlocks;
        double pullZ = (holder.z - leashed.getZ()) / leashDistanceBlocks;
        leashed.setDeltaMovement(
                leashed.getDeltaMovement()
                        .add(Math.copySign(pullX * pullX * 0.4, pullX), Math.copySign(pullY * pullY * 0.4, pullY),
                                Math.copySign(pullZ * pullZ * 0.4, pullZ)));
    }
}
