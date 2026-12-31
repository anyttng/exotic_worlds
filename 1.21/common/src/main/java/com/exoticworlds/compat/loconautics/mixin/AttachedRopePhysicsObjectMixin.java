package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RopeAnchors;
import com.exoticworlds.compat.sable.SableRope;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.strand.AttachedRopePhysicsObject;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;

import it.unimi.dsi.fastutil.objects.ObjectList;
import net.minecraft.server.level.ServerLevel;

@Mixin(value = AttachedRopePhysicsObject.class, remap = false)
public abstract class AttachedRopePhysicsObjectMixin {
    @ModifyReturnValue(method = "pinnedEnd", at = @At("RETURN"))
    private @Nullable Vector3d exotic_worlds$pinNearestToChainEnd(@Nullable Vector3d pin,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) RopeHandle.AttachmentPoint point) {
        ObjectList<Vector3d> points = ((AttachedRopePhysicsObject) (Object) this).getPoints();
        if (pin == null || points.isEmpty() || !((Object) this instanceof SableRope)) {
            return pin;
        }

        return RopeAnchors.seatBeside(level,
                point == RopeHandle.AttachmentPoint.END ? points.getLast() : points.getFirst(), pin);
    }
}
