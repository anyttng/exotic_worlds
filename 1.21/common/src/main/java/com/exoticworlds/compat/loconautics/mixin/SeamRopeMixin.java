package com.exoticworlds.compat.loconautics.mixin;

import java.util.Collection;
import java.util.UUID;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.compat.loconautics.HeldKnot;
import com.exoticworlds.compat.loconautics.HeldKnotHolder;
import com.exoticworlds.compat.sable.SableRope;
import com.exoticworlds.compat.sable.SableRopeEnd;
import com.exoticworlds.compat.sable.SableRopeFrame;
import com.lycoris.loconautics.common.strand.AttachedRopePhysicsObject;
import com.lycoris.loconautics.common.strand.StrandEnd;
import com.lycoris.loconautics.content.hose.rope.HoseRope;
import com.lycoris.loconautics.content.steelcable.rope.SteelCableRope;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;

@Mixin(value = {SteelCableRope.class, HoseRope.class}, remap = false)
public abstract class SeamRopeMixin extends AttachedRopePhysicsObject implements SableRope {
    protected SeamRopeMixin(UUID id, Collection<Vector3d> points, double collisionRadius) {
        super(id, points, collisionRadius);
    }

    @Override
    public @Nullable SableRopeEnd exotic_worlds$getRopeEnd(RopeHandle.AttachmentPoint point) {
        StrandEnd end = endOf(point);
        return end == null ? null : new SableRopeEnd(end.subLevelId(), end.local());
    }

    @Override
    public void exotic_worlds$reenterPhysics(SubLevelPhysicsSystem system) {
        HeldKnot held = ((HeldKnotHolder) (Object) knotGrab()).exotic_worlds$getHeldKnot();
        SableRopeFrame.reenterPhysics(system, this);
        if (held != null) {
            held.holdAgain(knotGrab());
        }
    }
}
