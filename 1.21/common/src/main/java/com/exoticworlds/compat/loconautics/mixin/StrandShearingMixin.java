package com.exoticworlds.compat.loconautics.mixin;

import java.util.List;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.strand.StrandShearing;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = StrandShearing.class, remap = false)
public abstract class StrandShearingMixin {
    @WrapOperation(method = "cut", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$obstructionNearestToEye(Vec3 obstruction, Vec3 eye, Operation<Double> original,
            @Local(argsOnly = true) ServerPlayer player) {
        return original.call(NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(player.level()), eye,
                obstruction), eye);
    }

    @WrapOperation(method = "cut", at = @At(value = "INVOKE",
            target = "Lcom/lycoris/loconautics/common/strand/StrandShearing;hitDistanceSquared("
                    + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/util/List;)D"))
    private static double exotic_worlds$sightNearestToRope(Vec3 from, Vec3 to, List<Vector3d> points,
            Operation<Double> original, @Local(argsOnly = true) ServerPlayer player) {
        DeckTransformation seat = points.isEmpty() ? DeckTransformation.IDENTITY
                : NearestCopy.transformationToward(WorldLoopAttachments.getWrappedFoldOfReader(player.level()),
                        JomlVectors.read(points.getFirst()), from);
        return original.call(seat.apply(from), seat.apply(to), points);
    }
}
