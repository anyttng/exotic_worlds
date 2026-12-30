package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.periodic.SimplexLattice;
import com.exoticworlds.engine.noise.SimplexSlots;
import com.exoticworlds.engine.noise.cuboid.CuboidSimplexStandIn;

import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

// Below the default 1000, or another mod's INVOKE injector into the overwritten getValue is refused at load.
@Mixin(value = PerlinSimplexNoise.class, priority = 900)
public class PerlinSimplexNoiseMixin {
    @Shadow
    @Final
    private SimplexNoise[] noiseLevels;

    @Shadow
    @Final
    private double highestFreqValueFactor;

    @Shadow
    @Final
    private double highestFreqInputFactor;

    @Unique
    private final SimplexSlots exotic_worlds$slots = new SimplexSlots();

    @Overwrite
    public double getValue(double x, double z, boolean shouldUseNoiseStart) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation != null) {
            return this.exotic_worlds$periodicValue(generation, x, z, shouldUseNoiseStart);
        }

        double value = 0.0;
        double factor = this.highestFreqInputFactor;
        double valueFactor = this.highestFreqValueFactor;
        for (SimplexNoise noiseLevel : this.noiseLevels) {
            if (noiseLevel != null) {
                value += noiseLevel.getValue(x * factor + (shouldUseNoiseStart ? noiseLevel.xo : 0.0),
                        z * factor + (shouldUseNoiseStart ? noiseLevel.yo : 0.0)) * valueFactor;
            }

            factor /= 2.0;
            valueFactor *= 2.0;
        }

        return value;
    }

    @Unique
    private double exotic_worlds$periodicValue(Context generation, double x, double z, boolean shouldUseNoiseStart) {
        WorldFold fold = generation.getFold();
        CuboidAtlas atlas = fold.getCuboidAtlas();
        if (atlas != null) {
            return this.exotic_worlds$cuboidValue(fold, atlas, generation.getHorizontalScale(), x, z);
        }

        SimplexLattice[] lattices = this.exotic_worlds$slots.octaves(fold, generation.getHorizontalScale(),
                this.highestFreqInputFactor, this.noiseLevels.length);
        double value = 0.0;
        double valueFactor = this.highestFreqValueFactor;
        for (int i = 0; i < lattices.length; i++) {
            SimplexNoise noiseLevel = this.noiseLevels[i];
            if (noiseLevel != null) {
                value += lattices[i].sample(((SimplexNoiseAccessor) (Object) noiseLevel).exotic_worlds$permutations(),
                        shouldUseNoiseStart ? noiseLevel.xo : 0.0, shouldUseNoiseStart ? noiseLevel.yo : 0.0, x, z) * valueFactor;
            }

            valueFactor *= 2.0;
        }

        return value;
    }

    @Unique
    private double exotic_worlds$cuboidValue(WorldFold fold, CuboidAtlas atlas, double scale, double x, double z) {
        CuboidSimplexStandIn[] standIns = this.exotic_worlds$slots.standIns(fold, atlas, scale,
                this.highestFreqInputFactor, this.noiseLevels);
        double value = 0.0;
        double valueFactor = this.highestFreqValueFactor;
        for (CuboidSimplexStandIn standIn : standIns) {
            if (standIn != null) {
                value += standIn.sample(x, z) * valueFactor;
            }

            valueFactor *= 2.0;
        }

        return value;
    }
}
