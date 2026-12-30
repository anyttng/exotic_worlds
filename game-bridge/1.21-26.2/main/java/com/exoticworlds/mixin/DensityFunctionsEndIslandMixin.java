package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.EndIslandHeights;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.PeriodicEndIslands;
import com.exoticworlds.engine.noise.cuboid.CuboidEndIslandsSlot;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

// C2ME @Overwrites compute at priority 1100; applying below that loses this wrap under C2ME.
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$EndIslandDensityFunction", priority = 1200)
public class DensityFunctionsEndIslandMixin {
    @Shadow
    @Final
    private SimplexNoise islandNoise;

    @Unique
    private final CuboidEndIslandsSlot exotic_worlds$cuboidIslands = new CuboidEndIslandsSlot();

    @WrapMethod(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D")
    private double exotic_worlds$loopedCompute(DensityFunction.FunctionContext context, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(context);
        }

        WorldFold fold = generation.getFold();
        CuboidAtlas atlas = fold.getCuboidAtlas();
        if (atlas != null) {
            return EndIslandHeights.density(PeriodicEndIslands.cuboidHeightValue(this.islandNoise, fold,
                    this.exotic_worlds$cuboidIslands.getIslands(fold, atlas), context.blockX(), context.blockZ()));
        }

        return EndIslandHeights.density(PeriodicEndIslands.heightValue(this.islandNoise, fold,
                context.blockX(), context.blockZ()));
    }
}
