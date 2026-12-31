package com.exoticworlds.compat.sable.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.Rapier3D", remap = false)
public interface Rapier3DInvoker {
    @Invoker("getID")
    static int exotic_worlds$bodyId(PhysicsPipelineBody body) {
        throw new AssertionError();
    }

    @Invoker("addRotaryConstraint")
    static long exotic_worlds$addRotaryConstraint(long scene, int bodyA, int bodyB, double x1, double y1, double z1,
            double x2, double y2, double z2, double normalX1, double normalY1, double normalZ1, double normalX2,
            double normalY2, double normalZ2) {
        throw new AssertionError();
    }

    @Invoker("setConstraintFrame")
    static void exotic_worlds$setConstraintFrame(long scene, long handle, int side, double x, double y, double z,
            double qx, double qy, double qz, double qw) {
        throw new AssertionError();
    }

    @Invoker("setConstraintContactsEnabled")
    static void exotic_worlds$setConstraintContactsEnabled(long scene, long handle, boolean areEnabled) {
        throw new AssertionError();
    }

    @Invoker("setConstraintMotor")
    static void exotic_worlds$setConstraintMotor(long scene, long handle, int axis, double target, double stiffness,
            double damping, boolean hasForceLimit, double maxForce) {
        throw new AssertionError();
    }

    @Invoker("removeConstraint")
    static void exotic_worlds$removeConstraint(long scene, long handle) {
        throw new AssertionError();
    }
}
