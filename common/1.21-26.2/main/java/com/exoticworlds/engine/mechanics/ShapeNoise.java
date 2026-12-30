package com.exoticworlds.engine.mechanics;

import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.OctaveField;
import com.exoticworlds.engine.noise.ShiftField;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SmearedField;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public interface ShapeNoise {
    NoiseField compileNoise(Context context, NormalNoise noise);

    OctaveField compileOctaves(Context context, PerlinNoise noise);

    OctaveField compileLeaf(Context context, ImprovedNoise noise);

    SmearedField compileSmearedStack(Context context, PerlinNoise stack, int octaveCount, double xzMultiplier,
            double xzFactor);

    ShiftField compileTransposedShift(NormalNoise noise);

    WarpField compileWarp(WarpSlot.Request request);

    SimplexField createSimplexField(double scale, SimplexNoise noise);

    EndIslandField createEndIslandField(SimplexNoise islandNoise);

    float getMainIslandHeight(int blockX, int blockZ);
}
