package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.railwayteam.railways.content.coupling.coupler.TrackCouplerBlockEntity;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(TrackCouplerBlockEntity.class)
public class TrackCouplerBlockEntityMixin {
    @Unique
    private static final String GET_OPERATION_INFO_REVERSED = "getOperationInfo(Z)"
            + "Lcom/railwayteam/railways/content/coupling/coupler/TrackCouplerBlockEntity$OperationInfo;";

    @WrapOperation(method = "isCarriageWheelOnPoint",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_ADD))
    private Vec3 exotic_worlds$bogeyCenterAcrossSeam(Vec3 wheel, Vec3 otherWheel, Operation<Vec3> original) {
        return original.call(wheel, exotic_worlds$nearest(wheel, otherWheel));
    }

    @WrapOperation(method = "isCarriageWheelOnPoint",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private double exotic_worlds$bogeyToCouplerThroughSeam(Vec3 bogey, Vec3 coupler, Operation<Double> original) {
        return original.call(bogey, exotic_worlds$nearest(bogey, coupler));
    }

    @WrapOperation(method = GET_OPERATION_INFO_REVERSED,
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$trainSpanThroughSeam(Vec3 secondary, Vec3 primary, Operation<Vec3> original) {
        return original.call(secondary, exotic_worlds$nearest(secondary, primary));
    }

    @Unique
    private Vec3 exotic_worlds$nearest(Vec3 anchor, Vec3 target) {
        return SeamRange.toward(((BlockEntity) (Object) this).getLevel(), anchor, target);
    }
}
