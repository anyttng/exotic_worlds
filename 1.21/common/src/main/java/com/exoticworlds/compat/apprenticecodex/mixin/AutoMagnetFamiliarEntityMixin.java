package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.automagnet.AutoMagnetFamiliarEntity;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = AutoMagnetFamiliarEntity.class, remap = false)
public abstract class AutoMagnetFamiliarEntityMixin {
    @ModifyExpressionValue(method = "canCollectItem",
            at = @At(value = "INVOKE", target = InjectionTargets.ITEM_ENTITY_POSITION))
    private static Vec3 exotic_worlds$itemBesideOwner(Vec3 position, @Local(argsOnly = true) ItemEntity item,
            @Local(argsOnly = true) Vec3 owner) {
        return SeamRange.toward(item, owner, position);
    }

    @ModifyExpressionValue(method = "canCollectOrb",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ExperienceOrb;position()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 exotic_worlds$orbBesideOwner(Vec3 position, @Local(argsOnly = true) ExperienceOrb orb,
            @Local(argsOnly = true) Vec3 owner) {
        return SeamRange.toward(orb, owner, position);
    }
}
