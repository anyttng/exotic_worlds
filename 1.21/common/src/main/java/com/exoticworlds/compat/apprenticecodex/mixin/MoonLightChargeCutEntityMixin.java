package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.moonlight.MoonLightChargeCutEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = MoonLightChargeCutEntity.class, remap = false)
public abstract class MoonLightChargeCutEntityMixin {
    @WrapOperation(method = "applyDamageAlongSegment",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideCut(Entity target, Operation<AABB> original,
            @Local(name = "startPos") Vec3 start) {
        return FoldedBoxQuery.toward(target, start, original.call(target));
    }
}
