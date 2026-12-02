package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.bloodbrand.BloodBrandBurst;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = BloodBrandBurst.class, remap = false)
public abstract class BloodBrandBurstMixin {
    @WrapOperation(method = "burst",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX, ordinal = 0))
    private static AABB exotic_worlds$targetBoxBesideBurst(Entity target, Operation<AABB> original,
            @Local(name = "center") Vec3 center) {
        return FoldedBoxQuery.toward(target, center, original.call(target));
    }
}
