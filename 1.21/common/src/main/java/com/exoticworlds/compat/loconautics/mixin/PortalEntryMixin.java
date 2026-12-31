package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.portal.PortalEntry;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.world.phys.Vec3;

@Mixin(value = PortalEntry.class, remap = false)
public abstract class PortalEntryMixin {
    @ModifyVariable(method = "cutOf", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Vec3 exotic_worlds$planeBesideBody(Vec3 planePoint, @Local(argsOnly = true) ServerSubLevel body) {
        return RailAnchors.nearestCopy(body.getLevel(), body.logicalPose().position(), planePoint);
    }
}
