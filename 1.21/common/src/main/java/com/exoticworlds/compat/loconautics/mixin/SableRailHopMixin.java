package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.SableRailHop;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SableRailHop.class, remap = false)
public abstract class SableRailHopMixin {
    @ModifyExpressionValue(method = "scanHost",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/rail/SableRailHop;toWorldPos"
                            + "(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lnet/minecraft/world/phys/Vec3;)"
                            + "Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 exotic_worlds$railPointNearSearch(Vec3 railPoint, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true, ordinal = 0) Vec3 searchedFrom) {
        return CreateSeamFold.nearestCopy(level, searchedFrom, railPoint);
    }
}
