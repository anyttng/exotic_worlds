package com.exoticworlds.compat.sable;

import org.jspecify.annotations.Nullable;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;

public interface SableRope {
    @Nullable SableRopeEnd exotic_worlds$getRopeEnd(RopeHandle.AttachmentPoint point);

    default void exotic_worlds$reenterPhysics(SubLevelPhysicsSystem system) {
        SableRopeFrame.reenterPhysics(system, (RopePhysicsObject) this);
    }
}
