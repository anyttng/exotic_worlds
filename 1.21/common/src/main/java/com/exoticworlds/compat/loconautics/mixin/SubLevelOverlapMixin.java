package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.lycoris.loconautics.common.sable.SubLevelOverlap;

import dev.ryanhcode.sable.sublevel.SubLevel;

@Mixin(value = SubLevelOverlap.class, remap = false)
public abstract class SubLevelOverlapMixin {
    @WrapMethod(method = "test(Ldev/ryanhcode/sable/sublevel/SubLevel;Ldev/ryanhcode/sable/sublevel/SubLevel;"
            + "Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)"
            + "Lcom/lycoris/loconautics/common/sable/SubLevelOverlap$Hit;")
    private static SubLevelOverlap.@Nullable Hit exotic_worlds$testNearestCopy(@Nullable SubLevel a,
            @Nullable SubLevel b, @Nullable Vector3dc shiftA, @Nullable Vector3dc shiftB,
            Operation<SubLevelOverlap.@Nullable Hit> original) {
        if (a == null || b == null) {
            return original.call(a, b, shiftA, shiftB);
        }

        Vector3dc position = b.logicalPose().position();
        Vector3dc nearest = RailAnchors.nearestCopy(a.getLevel(), a.logicalPose().position(), position);
        if (nearest == position) {
            return original.call(a, b, shiftA, shiftB);
        }

        Vector3d shift = nearest.sub(position, new Vector3d());
        return original.call(a, b, shiftA, shiftB == null ? shift : shift.add(shiftB));
    }
}
