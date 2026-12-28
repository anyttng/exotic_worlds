package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.station.TrainStations;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = TrainStations.class, remap = false)
public abstract class TrainStationsMixin {
    @ModifyExpressionValue(method = "updateStationPresence",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/SableTrain;atStationPos()Lorg/joml/Vector3dc;"))
    private static @Nullable Vector3dc exotic_worlds$stationNearestToBody(@Nullable Vector3dc stoppedAt,
            @Local(argsOnly = true) SableTrain train, @Local ServerSubLevel body) {
        return stoppedAt == null ? null : NearestCopy.toward(WorldLoopAttachments.getWrappedFold(train.level()),
                body.logicalPose().position(), stoppedAt);
    }
}
