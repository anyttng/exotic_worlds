package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.lunaraim.LunarAimArrowEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

@Mixin(value = LunarAimArrowEntity.class, remap = false)
public abstract class LunarAimArrowEntityMixin {
    @WrapOperation(method = "updateHoming",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideArrow(Entity target, Operation<AABB> original) {
        Entity arrow = (Entity) (Object) this;
        return FoldedBoxQuery.toward(target, arrow.position(), original.call(target));
    }
}
