package com.exoticworlds.compat.sable;

import java.util.Objects;

import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.JomlVectors;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;

import net.minecraft.world.phys.Vec3;

public final class SableMotorGoal {
    public static final int LINEAR_AXES = ConstraintJointAxis.LINEAR.length;

    private final SableStaticAnchor anchor;
    private final double[] targets = new double[LINEAR_AXES];
    private final double[] stiffness = new double[LINEAR_AXES];
    private final double[] damping = new double[LINEAR_AXES];
    private final boolean[] forceLimited = new boolean[LINEAR_AXES];
    private final double[] maxForce = new double[LINEAR_AXES];
    private int written;
    private @Nullable Vector3d seated;

    private SableMotorGoal(SableStaticAnchor anchor) {
        this.anchor = anchor;
    }

    public static @Nullable SableMotorGoal of(SableStaticAnchor anchor) {
        return anchor.isFirst() && !anchor.isRotary() ? new SableMotorGoal(anchor) : null;
    }

    public boolean tryRecord(int axis, double target, double stiffness, double damping, boolean hasForceLimit,
            double maxForce) {
        if (axis < 0 || axis >= LINEAR_AXES) {
            return false;
        }

        this.targets[axis] = target;
        this.stiffness[axis] = stiffness;
        this.damping[axis] = damping;
        this.forceLimited[axis] = hasForceLimit;
        this.maxForce[axis] = maxForce;
        this.written |= 1 << axis;
        return true;
    }

    public int reseat() {
        if (this.written == 0) {
            return 0;
        }

        Vector3d correction = this.seatCorrection();
        if (Objects.equals(correction, this.seated)) {
            return 0;
        }

        this.seated = correction;
        return this.written;
    }

    public double getSeatedTarget(int axis) {
        return this.seated == null ? this.targets[axis] : this.targets[axis] + this.seated.get(axis);
    }

    public double getStiffness(int axis) {
        return this.stiffness[axis];
    }

    public double getDamping(int axis) {
        return this.damping[axis];
    }

    public boolean isForceLimited(int axis) {
        return this.forceLimited[axis];
    }

    public double getMaxForce(int axis) {
        return this.maxForce[axis];
    }

    public @Nullable Vector3d seatCorrection() {
        PhysicsPipelineBody body = this.anchor.getBody();
        if (body.isRemoved()) {
            return null;
        }

        return SeamFrame.unbound(() -> {
            Vec3 held = SableBodyPose.anchorInWorld(body, this.anchor.getBodyAnchor());
            if (held == null) {
                return null;
            }

            Quaterniondc orientation = this.anchor.getOrientation();
            Vector3d goal = orientation
                    .transform(new Vector3d(this.targets[0], this.targets[1], this.targets[2]))
                    .add(this.anchor.getPosition());
            DeckTransformation seat = this.anchor.getFold().nearestCopyTransformation(held, JomlVectors.read(goal));
            if (seat.isIdentity()) {
                return null;
            }

            return orientation.transformInverse(SableRigidShift.translationOf(seat));
        });
    }
}
