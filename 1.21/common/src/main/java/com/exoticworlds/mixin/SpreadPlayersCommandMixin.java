package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.engine.seam.SpreadArea;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.server.commands.SpreadPlayersCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

@Mixin(SpreadPlayersCommand.class)
public class SpreadPlayersCommandMixin {
    @Unique
    private static final String SPREAD_FOLD = "spreadFold";

    @Inject(method = "spreadPositions", at = @At("HEAD"))
    private static void exotic_worlds$resolveSpreadFold(Vec2 center, double spreadDistanceBlocks, ServerLevel level,
            RandomSource random, double minX, double minZ, double maxX, double maxZ, int maxHeight,
            SpreadPlayersCommand.Position[] positions, boolean respectTeams, CallbackInfo ci,
            @Share(SPREAD_FOLD) LocalRef<@Nullable WorldFold> spreadFold) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold != null && !SpreadArea.canFitInHalfTheWorld(fold, maxX - minX, maxZ - minZ)) {
            spreadFold.set(fold);
        }
    }

    // This line's bytecode carries no local names: Position ordinal 2 is the neighbor, 0 the position it pushes.
    @ModifyVariable(method = "spreadPositions", at = @At("STORE"), ordinal = 2)
    private static SpreadPlayersCommand.Position exotic_worlds$neighborThroughSeam(
            SpreadPlayersCommand.Position neighbor, @Local(ordinal = 0) SpreadPlayersCommand.Position position,
            @Share(SPREAD_FOLD) LocalRef<@Nullable WorldFold> spreadFold) {
        WorldFold fold = spreadFold.get();
        return fold == null ? neighbor : exotic_worlds$nearestCopy(fold, position, neighbor);
    }

    @WrapOperation(
            method = "spreadPositions",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/commands/SpreadPlayersCommand$Position;clamp(DDDD)Z"))
    private static boolean exotic_worlds$confineAcrossSeam(SpreadPlayersCommand.Position position, double minX,
            double minZ, double maxX, double maxZ, Operation<Boolean> original,
            @Share(SPREAD_FOLD) LocalRef<@Nullable WorldFold> spreadFold) {
        WorldFold fold = spreadFold.get();
        if (fold == null) {
            return original.call(position, minX, minZ, maxX, maxZ);
        }

        SpreadPositionAccessor accessor = (SpreadPositionAccessor) position;
        SpreadArea.Confined confined = SpreadArea.confine(fold, accessor.exotic_worlds$getX(),
                accessor.exotic_worlds$getZ(), minX, minZ, maxX, maxZ);
        accessor.exotic_worlds$setX(confined.x());
        accessor.exotic_worlds$setZ(confined.z());
        return confined.isClamped();
    }

    @WrapOperation(
            method = "spreadPositions",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/commands/SpreadPlayersCommand$Position;"
                            + "randomize(Lnet/minecraft/util/RandomSource;DDDD)V"))
    private static void exotic_worlds$randomizeAcrossSeam(SpreadPlayersCommand.Position position, RandomSource random,
            double minX, double minZ, double maxX, double maxZ, Operation<Void> original,
            @Share(SPREAD_FOLD) LocalRef<@Nullable WorldFold> spreadFold) {
        WorldFold fold = spreadFold.get();
        if (fold == null) {
            original.call(position, random, minX, minZ, maxX, maxZ);
            return;
        }

        TranslationLattice lattice = fold.getBlockLattice();
        WrapDomain xAxis = lattice.getX();
        WrapDomain zAxis = lattice.getZ();
        original.call(position, random,
                SpreadArea.randomMin(xAxis, minX, maxX), SpreadArea.randomMin(zAxis, minZ, maxZ),
                SpreadArea.randomMax(xAxis, minX, maxX), SpreadArea.randomMax(zAxis, minZ, maxZ));
    }

    @WrapOperation(
            method = "setPlayerPositions",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/commands/SpreadPlayersCommand$Position;dist(Lnet/minecraft/server/commands/SpreadPlayersCommand$Position;)D"))
    private static double exotic_worlds$distThroughSeam(SpreadPlayersCommand.Position position,
            SpreadPlayersCommand.Position target, Operation<Double> original,
            @Local(argsOnly = true) ServerLevel level) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        return original.call(position, fold == null ? target : exotic_worlds$nearestCopy(fold, position, target));
    }

    @Unique
    private static SpreadPlayersCommand.Position exotic_worlds$nearestCopy(WorldFold fold,
            SpreadPlayersCommand.Position anchor, SpreadPlayersCommand.Position target) {
        SpreadPositionAccessor from = (SpreadPositionAccessor) anchor;
        SpreadPositionAccessor to = (SpreadPositionAccessor) target;
        Vec3 raw = new Vec3(to.exotic_worlds$getX(), 0.0, to.exotic_worlds$getZ());
        Vec3 nearest = fold.nearestCopy(new Vec3(from.exotic_worlds$getX(), 0.0, from.exotic_worlds$getZ()), raw);
        if (nearest == raw) {
            return target;
        }

        SpreadPlayersCommand.Position copy = SpreadPositionAccessor.exotic_worlds$create();
        ((SpreadPositionAccessor) copy).exotic_worlds$setX(nearest.x);
        ((SpreadPositionAccessor) copy).exotic_worlds$setZ(nearest.z);
        return copy;
    }
}
