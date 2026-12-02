package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.utility.RaycastTools;
import jp.aquafactory.apprenticecodex.utility.RaycastTools.HorizontalOrientedBox;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = RaycastTools.class, remap = false)
public abstract class RaycastToolsMixin {
    @WrapOperation(
            method = "raycast(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;DDDLnet/minecraft/world/level/ClipContext$Block;Ljava/util/function/Predicate;)Ljp/aquafactory/apprenticecodex/utility/RaycastTools$TargetResult;",
            at = {
                    @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX, ordinal = 1),
                    @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX, ordinal = 2)})
    private static AABB exotic_worlds$hitBoxThroughSeam(Entity hit, Operation<AABB> original,
            @Local(name = "start") Vec3 start) {
        return FoldedBoxQuery.toward(hit, start, original.call(hit));
    }

    @WrapOperation(method = "raycastFromEyeWithAimAssist",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$assistedBoxThroughSeam(Entity candidate, Operation<AABB> original,
            @Local(name = "start") Vec3 start) {
        return FoldedBoxQuery.toward(candidate, start, original.call(candidate));
    }

    @WrapOperation(method = "lambda$findNearestEntityInForwardBox$3",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private static Vec3 exotic_worlds$forwardPointThroughSeam(Entity candidate, Operation<Vec3> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 origin) {
        return SeamRange.toward(candidate, origin, original.call(candidate));
    }

    @WrapOperation(
            method = "hasLineOfSight(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION,
                    ordinal = 1))
    private static Vec3 exotic_worlds$sightTargetThroughSeam(Entity target, Operation<Vec3> original,
            @Local(name = "from") Vec3 from) {
        return SeamRange.toward(target, from, original.call(target));
    }

    @WrapOperation(
            method = "hasLineOfSight(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$sightBoxThroughSeam(Entity target, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 from) {
        return FoldedBoxQuery.toward(target, from, original.call(target));
    }

    @WrapOperation(method = {"hitsAabb", "sampleBeamHits"},
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$probedBoxThroughSeam(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 point) {
        return FoldedBoxQuery.toward(candidate, point, original.call(candidate));
    }

    @WrapOperation(method = "hitsHorizontalOrientedBox",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$orientedBoxTargetThroughSeam(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true) HorizontalOrientedBox box) {
        return FoldedBoxQuery.toward(candidate, box.faceCenter(), original.call(candidate));
    }
}
