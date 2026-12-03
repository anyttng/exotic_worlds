package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.combustionjet.CombustionJetWaveEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

@Mixin(value = CombustionJetWaveEntity.class, remap = false)
public abstract class CombustionJetWaveEntityMixin {
    @WrapOperation(method = {"affectEntities", "hasClearPathToTarget"},
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideWave(Entity target, Operation<AABB> original) {
        return FoldedBoxQuery.toward(target, ((Entity) (Object) this).position(), original.call(target));
    }
}
