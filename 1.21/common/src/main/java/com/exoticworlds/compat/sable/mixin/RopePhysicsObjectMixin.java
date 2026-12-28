package com.exoticworlds.compat.sable.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.sable.SableConstraintEdge;
import com.exoticworlds.compat.sable.SableRope;
import com.exoticworlds.compat.sable.SableRopeFrame;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.sugar.Local;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;

import it.unimi.dsi.fastutil.objects.ObjectList;

@Mixin(value = RopePhysicsObject.class, remap = false)
public class RopePhysicsObjectMixin {
    @Shadow
    @Final
    protected ObjectList<Vector3d> points;

    @Unique
    private @Nullable WorldFold exotic_worlds$fold;

    @Unique
    private @Nullable SableConstraintEdge exotic_worlds$edge;

    @Inject(method = "onAddition", at = @At("HEAD"))
    private void exotic_worlds$joinEndsBeforeAddition(SubLevelPhysicsSystem system, CallbackInfo callback) {
        if (!((Object) this instanceof SableRope rope)) {
            return;
        }

        this.exotic_worlds$fold = WorldLoopAttachments.getWrappedFold(system.getLevel());
        if (this.exotic_worlds$fold != null) {
            this.exotic_worlds$edge = SableRopeFrame.joinEnds(system, this.exotic_worlds$fold,
                    (RopePhysicsObject) (Object) this, rope);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void exotic_worlds$dropEdge(CallbackInfo callback) {
        if (this.exotic_worlds$edge != null) {
            this.exotic_worlds$edge.drop();
            this.exotic_worlds$edge = null;
        }
    }

    @ModifyVariable(method = "addPoint", at = @At("HEAD"), argsOnly = true)
    private Vector3dc exotic_worlds$seatAddedPoint(Vector3dc position) {
        return SableRopeFrame.seatPin(this.exotic_worlds$fold, this.points, RopeHandle.AttachmentPoint.START, position);
    }

    @ModifyVariable(method = "setAttachment", at = @At("HEAD"), argsOnly = true)
    private Vector3dc exotic_worlds$seatBlockPin(Vector3dc location,
            @Local(argsOnly = true) RopeHandle.AttachmentPoint point, @Local(argsOnly = true) @Nullable ServerSubLevel body) {
        return body == null ? SableRopeFrame.seatPin(this.exotic_worlds$fold, this.points, point, location) : location;
    }
}
