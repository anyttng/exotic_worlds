package com.exoticworlds.compat.betterend.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.generator.IslandLayer;
import org.betterx.betterend.world.generator.TerrainGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.compat.betterend.EndTerrainLap;
import com.exoticworlds.compat.betterend.EndTerrainNoise;
import com.exoticworlds.compat.betterend.IslandLayerState;
import com.exoticworlds.compat.betterend.IslandLayerStateHolder;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.engine.fold.FoldedQuart;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;

import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

@Mixin(TerrainGenerator.class)
public class TerrainGeneratorMixin {
    @Unique
    private static final String IS_LAND = "isLand";

    @Unique
    private static final String CELL_SHIFT = "cellShift";

    @Unique
    private static final int LAYER_COUNT = 3;

    @Inject(method = "onServerLevelInit", at = @At("RETURN"))
    private static void exotic_worlds$captureLap(ServerLevel level, LevelStem levelStem, long seed, CallbackInfo ci) {
        if (level.dimension() == Level.END) {
            EndTerrainLap.capture(level);
        }
    }

    @WrapMethod(method = IS_LAND)
    private static Boolean exotic_worlds$isLandOnLap(int quartX, int quartZ, int maxHeight,
            Operation<Boolean> original) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        if (lap == null) {
            return original.call(quartX, quartZ, maxHeight);
        }

        long folded = FoldedQuart.fold(lap.getFold(), quartX, 0, quartZ);
        ReentrantLock locker = TerrainGeneratorAccessor.exotic_worlds$getLocker();
        locker.lock();
        try {
            List<IslandLayerStateHolder> layers = exotic_worlds$getLayers();
            List<IslandLayerState> saved = new ArrayList<>(layers.size());
            for (IslandLayerStateHolder layer : layers) {
                saved.add(layer.exotic_worlds$saveState());
            }

            try {
                return original.call(FoldedQuart.x(folded), FoldedQuart.z(folded), maxHeight);
            } finally {
                for (int index = 0; index < layers.size(); index++) {
                    layers.get(index).exotic_worlds$restoreState(saved.get(index));
                }
            }
        } finally {
            locker.unlock();
        }
    }

    @Unique
    private static List<IslandLayerStateHolder> exotic_worlds$getLayers() {
        List<IslandLayerStateHolder> layers = new ArrayList<>(LAYER_COUNT);
        for (IslandLayer layer : new IslandLayer[] {TerrainGeneratorAccessor.exotic_worlds$getLargeIslands(),
                TerrainGeneratorAccessor.exotic_worlds$getMediumIslands(),
                TerrainGeneratorAccessor.exotic_worlds$getSmallIslands()}) {
            if (layer != null) {
                layers.add((IslandLayerStateHolder) (Object) layer);
            }
        }

        return layers;
    }

    @Expression("? >> @(?)")
    @ModifyExpressionValue(method = IS_LAND, at = @At(value = BetterEndInjectionTargets.EXPRESSION, ordinal = 0))
    private static int exotic_worlds$keepCellShift(int shift, @Share(CELL_SHIFT) LocalIntRef cellShift) {
        cellShift.set(shift);
        return shift;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.X_SCALE_2D, BetterEndInjectionTargets.X_SCALE_3D})
    @ModifyExpressionValue(method = IS_LAND, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.Z_SCALE_2D, BetterEndInjectionTargets.Z_SCALE_3D})
    @ModifyExpressionValue(method = IS_LAND, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(method = IS_LAND, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private static double exotic_worlds$lapWarp(OpenSimplexNoise noise, double x, double z, Operation<Double> original,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale,
            @Share(CELL_SHIFT) LocalIntRef cellShift) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        return lap == null
                ? original.call(noise, x, z)
                : EndTerrainNoise.samplePlane(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), lap, x, z,
                        xScale.get(), zScale.get(), QuartPos.SIZE << cellShift.get());
    }

    @WrapOperation(method = IS_LAND, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_3D))
    private static double exotic_worlds$lapDetail(OpenSimplexNoise noise, double x, double y, double z,
            Operation<Double> original, @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        return lap == null
                ? original.call(noise, x, y, z)
                : EndTerrainNoise.sampleVolume(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), lap, x, y,
                        z, xScale.get(), zScale.get());
    }
}
