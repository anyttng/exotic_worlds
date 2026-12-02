package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.thermalprocess.ThermalProcessThrowerEntity;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ThermalProcessThrowerEntity.class, remap = false)
public abstract class ThermalProcessThrowerEntityMixin {
    @WrapOperation(method = "sampleBeamItemHits", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB exotic_worlds$itemBoxTowardBeam(ItemEntity item, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 start) {
        return FoldedBoxQuery.toward(item, start, original.call(item));
    }

    @ModifyExpressionValue(method = "lambda$processBeamItems$1",
            at = @At(value = "INVOKE", target = InjectionTargets.ITEM_ENTITY_POSITION))
    private static Vec3 exotic_worlds$seatItemBesideBeamStart(Vec3 position, @Local(argsOnly = true) Vec3 beamStart,
            @Local(argsOnly = true) ItemEntity item) {
        return SeamRange.toward(item, beamStart, position);
    }
}
