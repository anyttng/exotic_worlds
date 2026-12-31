package com.exoticworlds.engine.mechanics;

import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.exoticworlds.engine.noise.NoiseRequest;
import com.exoticworlds.engine.noise.ShiftKind;
import com.exoticworlds.engine.noise.SimplexField;

import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public interface ShapeNoise {
    DensitySampler compileNoise(FoldedCompileContext context, NoiseRequest request);

    DensitySampler compileStack(FoldedCompileContext context, NoiseStack stack, double xzScale, double yScale);

    DensitySampler compileShift(FoldedCompileContext context, Holder<NormalNoise> noise, NoiseStack stack,
            ShiftKind kind);

    DensitySampler createDistanceSampler(Vec3i point, DistanceMetric metric);

    CompiledOctaves compileContextOctaves(double scale, NoiseStack stack);

    SimplexField createSimplexField(double scale, SimplexNoise noise);

    EndIslandField createEndIslandField(SimplexNoise islandNoise);
}
