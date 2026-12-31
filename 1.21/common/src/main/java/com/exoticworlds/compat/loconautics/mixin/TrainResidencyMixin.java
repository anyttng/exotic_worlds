package com.exoticworlds.compat.loconautics.mixin;

import java.util.List;
import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.sable.SableSeamQuery;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.state.TrainResidency;

import dev.ryanhcode.sable.companion.math.BoundingBox3dc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TrainResidency.class, remap = false)
public abstract class TrainResidencyMixin {
    @Unique
    private static final double ABOARD_MARGIN_BLOCKS = 1.0;

    @WrapOperation(method = "playerAboard",
            at = @At(value = "INVOKE", target = InjectionTargets.SERVER_LEVEL_GET_PLAYERS))
    private static List<ServerPlayer> exotic_worlds$aboardAcrossSeam(ServerLevel level,
            Predicate<? super ServerPlayer> aboard, Operation<List<ServerPlayer>> original,
            @Local BoundingBox3dc box) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return original.call(level, aboard);
        }

        Vec3 center = SableSeamQuery.centerOf(box);
        AABB reach = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                .inflate(ABOARD_MARGIN_BLOCKS);
        Predicate<ServerPlayer> aboardAcrossSeam = player -> reach.contains(
                fold.nearestCopy(center, player.getBoundingBox().getCenter()));
        return original.call(level, aboardAcrossSeam);
    }
}
