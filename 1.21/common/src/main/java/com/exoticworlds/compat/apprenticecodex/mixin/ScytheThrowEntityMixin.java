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

import jp.aquafactory.apprenticecodex.item.spellreaperscythe.ScytheThrowEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ScytheThrowEntity.class, remap = false)
public abstract class ScytheThrowEntityMixin {
    private static final String VEC3_LERP =
            "Lnet/minecraft/world/phys/Vec3;lerp(Lnet/minecraft/world/phys/Vec3;D)Lnet/minecraft/world/phys/Vec3;";

    private static final String HAND_POSITION =
            "Ljp/aquafactory/apprenticecodex/item/spellreaperscythe/ScytheThrowEntity;"
                    + "handPosition(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/phys/Vec3;";

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = VEC3_LERP))
    private Vec3 exotic_worlds$outwardStepBesideScythe(Vec3 next) {
        Entity scythe = (Entity) (Object) this;
        return SeamRange.toward(scythe, scythe.position(), next);
    }

    @ModifyExpressionValue(method = {"tick", "recall"}, at = @At(value = "INVOKE", target = HAND_POSITION), require = 2)
    private Vec3 exotic_worlds$handBesideScythe(Vec3 hand) {
        Entity scythe = (Entity) (Object) this;
        return SeamRange.toward(scythe, scythe.position(), hand);
    }

    @WrapOperation(method = {"sweep", "sweepNarrow"},
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX), require = 5)
    private AABB exotic_worlds$candidateBoxBesideSweep(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 from) {
        return FoldedBoxQuery.toward(candidate, from, original.call(candidate));
    }
}
