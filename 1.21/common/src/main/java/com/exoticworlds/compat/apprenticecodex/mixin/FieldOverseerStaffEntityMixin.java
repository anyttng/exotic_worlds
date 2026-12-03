package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.fieldoverseer.FieldOverseerStaffEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = FieldOverseerStaffEntity.class, remap = false)
public abstract class FieldOverseerStaffEntityMixin {
    @Shadow
    private BlockPos anchorPos;

    @WrapOperation(method = "lambda$strike$2",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$candidateBoxBesideImpact(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 impact) {
        return FoldedBoxQuery.toward(candidate, impact, original.call(candidate));
    }

    @ModifyVariable(method = "configure", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockPos exotic_worlds$foldAnchor(BlockPos anchor) {
        return WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(anchor);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void exotic_worlds$foldLoadedAnchor(CompoundTag tag, CallbackInfo ci) {
        this.anchorPos = WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(this.anchorPos);
    }
}
