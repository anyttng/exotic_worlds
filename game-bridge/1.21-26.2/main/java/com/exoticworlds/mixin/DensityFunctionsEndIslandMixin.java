package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.EndIslandHeights;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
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
    private final ContextKeyedCache<EndIslandField> exotic_worlds$islands = new ContextKeyedCache<>();

    @WrapMethod(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D")
    private double exotic_worlds$loopedCompute(DensityFunction.FunctionContext context, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(context);
        }

        WorldFold fold = generation.getFold();
        ShapeNoise shapeNoise = ShapeMechanics.of(fold).getNoise();
        EndIslandField islands = this.exotic_worlds$islands.find(fold, generation);
        if (islands == null) {
            islands = this.exotic_worlds$islands.put(fold, generation,
                    shapeNoise.createEndIslandField(this.islandNoise));
        }

        return EndIslandHeights.density(Math.max(
                shapeNoise.getMainIslandHeight(context.blockX(), context.blockZ()),
                islands.outerHeightValue(context.blockX(), context.blockZ())));
    }
}
