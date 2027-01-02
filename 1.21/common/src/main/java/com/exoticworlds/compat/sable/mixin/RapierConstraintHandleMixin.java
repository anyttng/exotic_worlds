package com.exoticworlds.compat.sable.mixin;

import org.joml.Quaterniondc;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.sable.SableConstraintEdge;
import com.exoticworlds.compat.sable.SableConstraintEdgeHolder;
import com.exoticworlds.compat.sable.SableConstraintGraph;
import com.exoticworlds.compat.sable.SableJointSettings;
import com.exoticworlds.compat.sable.SableMotorGoal;
import com.exoticworlds.compat.sable.SableMotorGoalHolder;
import com.exoticworlds.compat.sable.SableStaticAnchor;
import com.exoticworlds.compat.sable.SableStaticJoint;
import com.exoticworlds.core.fold.transform.DeckTransformation;

import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.constraint.RapierConstraintHandle", remap = false)
public abstract class RapierConstraintHandleMixin implements SableMotorGoalHolder, SableConstraintEdgeHolder, SableStaticJoint {
    @Unique
    private static final int FIRST_FRAME = 0;

    @Unique
    private static final int SECOND_FRAME = 1;

    @Unique
    private static final int WORLD_BODY = -1;

    @Shadow
    @Final
    protected long sceneHandle;

    @Shadow
    @Final
    @Mutable
    protected long handle;

    @Unique
    private @Nullable SableMotorGoal exotic_worlds$motorGoal;

    @Unique
    private @Nullable SableConstraintEdge exotic_worlds$constraintEdge;

    @Unique
    private @Nullable SableStaticAnchor exotic_worlds$staticAnchor;

    @Unique
    private @Nullable SableConstraintGraph exotic_worlds$anchorGraph;

    @Unique
    private @Nullable SableJointSettings exotic_worlds$settings;

    @Shadow
    public abstract boolean isValid();

    @Override
    public @Nullable SableMotorGoal exotic_worlds$motorGoal() {
        return this.exotic_worlds$motorGoal;
    }

    @Override
    public void exotic_worlds$constraintEdge(@Nullable SableConstraintEdge edge) {
        this.exotic_worlds$constraintEdge = edge;
    }

    @Override
    public @Nullable SableStaticAnchor exotic_worlds$staticAnchor() {
        return this.exotic_worlds$staticAnchor;
    }

    @Override
    public void exotic_worlds$anchorToWorld(SableStaticAnchor anchor, SableConstraintGraph graph) {
        this.exotic_worlds$staticAnchor = anchor;
        this.exotic_worlds$anchorGraph = graph;
        this.exotic_worlds$motorGoal = SableMotorGoal.of(anchor);
        this.exotic_worlds$settings = anchor.isRotary() ? new SableJointSettings() : null;
        graph.recordStatic(anchor.getBody(), this);
    }

    @Override
    public void exotic_worlds$followLap(DeckTransformation lap) {
        SableStaticAnchor anchor = this.exotic_worlds$staticAnchor;
        if (anchor == null || !this.isValid() || !anchor.tryFollow(lap)) {
            return;
        }

        if (anchor.getSeatedConfiguration() instanceof RotaryConstraintConfiguration seated) {
            this.exotic_worlds$joinAgain(anchor, seated);
            return;
        }

        Vector3dc position = anchor.getPosition();
        Quaterniondc orientation = anchor.getOrientation();
        Rapier3DInvoker.exotic_worlds$setConstraintFrame(this.sceneHandle, this.handle,
                anchor.isFirst() ? FIRST_FRAME : SECOND_FRAME, position.x(), position.y(), position.z(),
                orientation.x(), orientation.y(), orientation.z(), orientation.w());
    }

    // A rotary joint derives its frame rotation from the axis natively, so writing a frame would move its motor's zero.
    @Unique
    private void exotic_worlds$joinAgain(SableStaticAnchor anchor, RotaryConstraintConfiguration seated) {
        int body = Rapier3DInvoker.exotic_worlds$bodyId(anchor.getBody());
        Vector3dc first = seated.pos1();
        Vector3dc second = seated.pos2();
        Vector3dc firstNormal = seated.normal1();
        Vector3dc secondNormal = seated.normal2();
        long replaced = this.handle;
        this.handle = Rapier3DInvoker.exotic_worlds$addRotaryConstraint(this.sceneHandle,
                anchor.isFirst() ? WORLD_BODY : body, anchor.isFirst() ? body : WORLD_BODY,
                first.x(), first.y(), first.z(), second.x(), second.y(), second.z(),
                firstNormal.x(), firstNormal.y(), firstNormal.z(),
                secondNormal.x(), secondNormal.y(), secondNormal.z());
        Rapier3DInvoker.exotic_worlds$removeConstraint(this.sceneHandle, replaced);
        if (this.exotic_worlds$settings != null) {
            this.exotic_worlds$settings.replay(this.sceneHandle, this.handle);
        }
    }

    @Override
    public void exotic_worlds$resendMotors() {
        SableMotorGoal goal = this.exotic_worlds$motorGoal;
        if (goal != null) {
            this.exotic_worlds$send(goal, goal.reseat());
        }
    }

    @Unique
    private void exotic_worlds$send(SableMotorGoal goal, int axes) {
        for (int linear = 0; linear < SableMotorGoal.LINEAR_AXES; linear++) {
            if ((axes & (1 << linear)) != 0) {
                Rapier3DInvoker.exotic_worlds$setConstraintMotor(this.sceneHandle, this.handle, linear,
                        goal.getSeatedTarget(linear), goal.getStiffness(linear), goal.getDamping(linear),
                        goal.isForceLimited(linear), goal.getMaxForce(linear));
            }
        }
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void exotic_worlds$forgetConstraint(CallbackInfo callback) {
        SableConstraintEdge edge = this.exotic_worlds$constraintEdge;
        if (edge != null) {
            edge.drop();
            this.exotic_worlds$constraintEdge = null;
        }

        SableStaticAnchor anchor = this.exotic_worlds$staticAnchor;
        SableConstraintGraph graph = this.exotic_worlds$anchorGraph;
        if (anchor != null && graph != null) {
            graph.dropStatic(anchor.getBody(), this);
        }

        this.exotic_worlds$staticAnchor = null;
        this.exotic_worlds$anchorGraph = null;
        this.exotic_worlds$motorGoal = null;
        this.exotic_worlds$settings = null;
    }

    @Inject(method = "setContactsEnabled", at = @At("RETURN"))
    private void exotic_worlds$keepContacts(boolean enabled, CallbackInfo callback) {
        if (this.exotic_worlds$settings != null) {
            this.exotic_worlds$settings.recordContacts(enabled);
        }
    }

    @WrapOperation(method = "setMotor",
            at = @At(value = "INVOKE",
                    target = "Ldev/ryanhcode/sable/physics/impl/rapier/Rapier3D;setConstraintMotor(JJIDDDZD)V"))
    private void exotic_worlds$seatMotorGoal(long sceneHandle, long handle, int axis, double target, double stiffness,
            double damping, boolean hasForceLimit, double maxForce, Operation<Void> original) {
        if (this.exotic_worlds$settings != null) {
            this.exotic_worlds$settings.recordMotor(axis, target, stiffness, damping, hasForceLimit, maxForce);
        }

        SableMotorGoal goal = this.exotic_worlds$motorGoal;
        if (goal == null || !goal.tryRecord(axis, target, stiffness, damping, hasForceLimit, maxForce)) {
            original.call(sceneHandle, handle, axis, target, stiffness, damping, hasForceLimit, maxForce);
            return;
        }

        int moved = goal.reseat();
        original.call(sceneHandle, handle, axis, goal.getSeatedTarget(axis), stiffness, damping, hasForceLimit,
                maxForce);
        this.exotic_worlds$send(goal, moved & ~(1 << axis));
    }
}
