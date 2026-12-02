package com.exoticworlds.compat.apprenticecodex.mixin;

import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.block.magneticstabilityanchor.MagneticStabilityAnchorProtection;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = MagneticStabilityAnchorProtection.class, remap = false)
public abstract class MagneticStabilityAnchorProtectionMixin {
    @Unique
    private static final String PREVENTS_ITEM_COLLECTION =
            "preventsItemCollection(Lnet/minecraft/world/entity/item/ItemEntity;)Z";

    @ModifyExpressionValue(method = PREVENTS_ITEM_COLLECTION,
            at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_AS_LONG))
    private static long exotic_worlds$foldItemChunkKey(long chunkKey, @Local(argsOnly = true) ItemEntity item) {
        return WorldLoopAttachments.getFold(item.level()).foldChunkKey(chunkKey);
    }

    @WrapOperation(method = PREVENTS_ITEM_COLLECTION,
            at = @At(value = "INVOKE",
                    target = "Ljp/aquafactory/apprenticecodex/block/magneticstabilityanchor/"
                            + "MagneticStabilityAnchorProtection;preventsItemCollection(Lnet/minecraft/world/phys/Vec3;"
                            + "Ljava/util/Set;)Z"))
    private static boolean exotic_worlds$itemBesideAnchors(Vec3 position, Set<BlockPos> anchors,
            Operation<Boolean> original, @Local(argsOnly = true) ItemEntity item) {
        Vec3 seated = anchors.isEmpty()
                ? position
                : SeamRange.toward(item, Vec3.atCenterOf(anchors.iterator().next()), position);
        return original.call(seated, anchors);
    }
}
