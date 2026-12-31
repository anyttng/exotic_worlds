package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.MainIslandHeight;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.OctaveField;
import com.exoticworlds.engine.noise.ShiftField;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SmearedField;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public record FlatNoise(PeriodicFold fold) implements ShapeNoise {
    @Override
    public NoiseField compileNoise(Context context, NormalNoise noise) {
        return PeriodicNoiseField.compile(this.fold, context, noise);
    }

    @Override
    public OctaveField compileOctaves(Context context, PerlinNoise noise) {
        return PeriodicOctaveSampler.compile(this.fold, context, noise);
    }

    @Override
    public OctaveField compileLeaf(Context context, ImprovedNoise noise) {
        return new PeriodicLeaf(PeriodicNoiseSampler.lattice(noise.p, noise.xo, noise.yo, noise.zo, this.fold, context,
                LapFloor.of(this.fold)));
    }

    @Override
    public SmearedField compileSmearedStack(Context context, PerlinNoise stack, int octaveCount,
            double xzMultiplier, double xzFactor) {
        return PeriodicSmearedStack.compile(this.fold, context, stack, octaveCount, xzMultiplier, xzFactor);
    }

    @Override
    public ShiftField compileTransposedShift(NormalNoise noise) {
        return new PeriodicTransposedShift(noise);
    }

    @Override
    public WarpField compileWarp(WarpSlot.Request request) {
        return PeriodicWarp.compile(this.fold, request);
    }

    @Override
    public SimplexField createSimplexField(double scale, SimplexNoise noise) {
        return SimplexLattice.of(this.fold, scale);
    }

    @Override
    public EndIslandField createEndIslandField(SimplexNoise islandNoise) {
        return new PeriodicEndIslands(this.fold.getChunkLattice(), islandNoise);
    }

    @Override
    public float getMainIslandHeight(int blockX, int blockZ) {
        TranslationLattice lattice = this.fold.getBlockLattice();
        return MainIslandHeight.heightValue(lattice.foldX(blockX, blockZ), lattice.foldZ(blockZ));
    }
}
