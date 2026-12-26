package com.exoticworlds.compat.sable.mixin;

import org.joml.Quaterniondc;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.compat.sable.SableStaticAnchor;
import com.exoticworlds.compat.sable.SableStaticJoint;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.constraint.generic.RapierGenericConstraintHandle",
        remap = false)
public class RapierGenericConstraintHandleMixin {
    @WrapMethod(method = "setFrame1")
    private void exotic_worlds$seatFirstFrame(Vector3dc localPosition, Quaterniondc localOrientation,
            Operation<Void> original) {
        original.call(this.exotic_worlds$seated(true, localPosition, localOrientation), localOrientation);
        ((SableStaticJoint) (Object) this).exotic_worlds$resendMotors();
    }

    @WrapMethod(method = "setFrame2")
    private void exotic_worlds$seatSecondFrame(Vector3dc localPosition, Quaterniondc localOrientation,
            Operation<Void> original) {
        original.call(this.exotic_worlds$seated(false, localPosition, localOrientation), localOrientation);
        ((SableStaticJoint) (Object) this).exotic_worlds$resendMotors();
    }

    @Unique
    private Vector3dc exotic_worlds$seated(boolean isFirst, Vector3dc position, Quaterniondc orientation) {
        SableStaticAnchor anchor = ((SableStaticJoint) (Object) this).exotic_worlds$staticAnchor();
        return anchor == null ? position : anchor.place(isFirst, position, orientation);
    }
}
