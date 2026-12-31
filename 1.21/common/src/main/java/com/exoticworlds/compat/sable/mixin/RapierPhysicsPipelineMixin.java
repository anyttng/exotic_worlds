package com.exoticworlds.compat.sable.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.sugar.Local;
import com.exoticworlds.compat.sable.SableConstraintEdgeHolder;
import com.exoticworlds.compat.sable.SableConstraintGraph;
import com.exoticworlds.compat.sable.SableConstraintGraphHolder;
import com.exoticworlds.compat.sable.SableConstraintJoin;
import com.exoticworlds.compat.sable.SableStaticAnchor;
import com.exoticworlds.compat.sable.SableStaticJoint;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;

import net.minecraft.server.level.ServerLevel;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
public class RapierPhysicsPipelineMixin implements SableConstraintGraphHolder {
    @Shadow
    @Final
    private ServerLevel level;

    @Unique
    private final SableConstraintGraph exotic_worlds$constraintGraph = new SableConstraintGraph();

    @Override
    public SableConstraintGraph exotic_worlds$constraintGraph() {
        return this.exotic_worlds$constraintGraph;
    }

    @ModifyVariable(method = "addConstraint", at = @At("HEAD"), argsOnly = true)
    private PhysicsConstraintConfiguration<?> exotic_worlds$seatBeforeConstraint(
            PhysicsConstraintConfiguration<?> configuration,
            @Local(argsOnly = true, ordinal = 0) PhysicsPipelineBody bodyA,
            @Local(argsOnly = true, ordinal = 1) PhysicsPipelineBody bodyB) {
        return SableConstraintJoin.seat(this.level, (PhysicsPipeline) (Object) this, bodyA, bodyB, configuration);
    }

    @Inject(method = "addConstraint", at = @At("RETURN"))
    private void exotic_worlds$recordConstraint(PhysicsPipelineBody bodyA, PhysicsPipelineBody bodyB,
            PhysicsConstraintConfiguration<?> configuration, CallbackInfoReturnable<PhysicsConstraintHandle> cir) {
        PhysicsConstraintHandle handle = cir.getReturnValue();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        if (handle == null || fold == null) {
            return;
        }

        if (bodyA != null && bodyB != null) {
            if (handle instanceof SableConstraintEdgeHolder holder) {
                holder.exotic_worlds$constraintEdge(this.exotic_worlds$constraintGraph.record(bodyA, bodyB));
            }

            return;
        }

        PhysicsPipelineBody body = bodyA == null ? bodyB : bodyA;
        if (body != null && handle instanceof SableStaticJoint joint) {
            joint.exotic_worlds$anchorToWorld(new SableStaticAnchor(fold, SableStaticAnchor.plotsOf(this.level), body,
                    bodyA == null, configuration), this.exotic_worlds$constraintGraph);
        }
    }
}
