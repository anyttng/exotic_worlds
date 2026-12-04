package com.exoticworlds.mixin;

import java.util.Comparator;
import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.FoldedOrder;
import com.exoticworlds.engine.seam.SeamRange;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.phys.Vec3;

@Mixin(Raid.class)
public class RaidMixin {
    @Shadow
    private BlockPos center;

    // 1.21.1 keeps the raid's level in a field — the methods folded below take no arguments at all, so the level has to
    // be shadowed rather than sugared out of the call.
    @Shadow
    @Final
    private ServerLevel level;

    @ModifyExpressionValue(
            method = "playSound",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.VEC3_AT_CENTER_OF))
    private Vec3 exotic_worlds$raidHornThroughSeam(Vec3 raidLoc, @Local ServerPlayer listener) {
        return SeamSteering.nearestCopy(listener, raidLoc);
    }

    @WrapOperation(
            method = "updateRaiders",
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_DIST_SQR))
    private double exotic_worlds$raiderDistanceThroughSeam(BlockPos raidCenter, Vec3i raiderPos,
            Operation<Double> original) {
        return original.call(raidCenter, SeamRange.toward(this.level, raidCenter, raiderPos));
    }

    @WrapOperation(
            method = "moveRaidCenterToNearbyVillageSection",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/SectionPos;cube(Lnet/minecraft/core/SectionPos;I)Ljava/util/stream/Stream;"))
    private Stream<SectionPos> exotic_worlds$villageSectionsThroughSeam(SectionPos cubeCenter, int radiusSections,
            Operation<Stream<SectionPos>> original) {
        Stream<SectionPos> sections = original.call(cubeCenter, radiusSections);
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        if (fold == null) {
            return sections;
        }

        long centerNode = cubeCenter.asLong();
        return sections.map(section -> SectionPos.of(fold.foldSectionNodeFrom(centerNode, section.asLong()))).distinct();
    }

    @ModifyArg(
            method = "moveRaidCenterToNearbyVillageSection",
            at = @At(value = "INVOKE", target = InjectionTargets.STREAM_MIN),
            index = 0)
    private Comparator<BlockPos> exotic_worlds$nearestVillageSectionThroughSeam(Comparator<BlockPos> original) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        if (fold == null) {
            return original;
        }

        return FoldedOrder.around(original, fold, this.center);
    }
}
