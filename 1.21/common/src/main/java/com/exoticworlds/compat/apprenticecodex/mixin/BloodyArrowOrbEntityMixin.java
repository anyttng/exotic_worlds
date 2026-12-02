package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.bloodyarrow.BloodyArrowOrbEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = BloodyArrowOrbEntity.class, remap = false)
public abstract class BloodyArrowOrbEntityMixin {
    @WrapOperation(method = "advanceScatter", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$waypointBesideOrb(Vec3 waypoint, Vec3 position, Operation<Vec3> original) {
        return original.call(SeamRange.toward((Entity) (Object) this, position, waypoint), position);
    }

    @WrapOperation(method = "canCollect",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideOrb(LivingEntity target, Operation<AABB> original) {
        Vec3 orb = ((Entity) (Object) this).getBoundingBox().getCenter();
        return FoldedBoxQuery.toward(target, orb, original.call(target));
    }
}
