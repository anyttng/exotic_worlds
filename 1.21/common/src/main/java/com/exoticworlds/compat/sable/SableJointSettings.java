package com.exoticworlds.compat.sable;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.sable.mixin.Rapier3DInvoker;

import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;

public final class SableJointSettings {
    private record Motor(double target, double stiffness, double damping, boolean hasForceLimit, double maxForce) {
    }

    private final @Nullable Motor[] motors = new Motor[ConstraintJointAxis.values().length];
    private @Nullable Boolean areContactsEnabled;

    public void recordMotor(int axis, double target, double stiffness, double damping, boolean hasForceLimit,
            double maxForce) {
        this.motors[axis] = new Motor(target, stiffness, damping, hasForceLimit, maxForce);
    }

    public void recordContacts(boolean areEnabled) {
        this.areContactsEnabled = areEnabled;
    }

    public void replay(long sceneHandle, long handle) {
        if (this.areContactsEnabled != null) {
            Rapier3DInvoker.exotic_worlds$setConstraintContactsEnabled(sceneHandle, handle, this.areContactsEnabled);
        }

        for (int axis = 0; axis < this.motors.length; axis++) {
            Motor motor = this.motors[axis];
            if (motor != null) {
                Rapier3DInvoker.exotic_worlds$setConstraintMotor(sceneHandle, handle, axis, motor.target(),
                        motor.stiffness(), motor.damping(), motor.hasForceLimit(), motor.maxForce());
            }
        }
    }
}
