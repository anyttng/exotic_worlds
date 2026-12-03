package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.utility.SummonedFirearmTools;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SummonedFirearmTools.class, remap = false)
public abstract class SummonedFirearmToolsMixin {
    @WrapOperation(method = "resolveEntityHit",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$aimBoxThroughSeam(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 start) {
        return FoldedBoxQuery.toward(candidate, start, original.call(candidate));
    }
}
