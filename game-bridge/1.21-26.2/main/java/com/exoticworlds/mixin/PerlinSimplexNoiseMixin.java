package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.SimplexStack;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SimplexSlots;

import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

// Below the default 1000, or another mod's INVOKE injector into the overwritten getValue is refused at load.
@Mixin(value = PerlinSimplexNoise.class, priority = 900)
public class PerlinSimplexNoiseMixin implements SimplexStack {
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
        SimplexField[] fields = this.exotic_worlds$slots.getFields(generation.getFold(),
                generation.getHorizontalScale(), this.highestFreqInputFactor, this.noiseLevels);
        double value = 0.0;
        double valueFactor = this.highestFreqValueFactor;
        for (int i = 0; i < fields.length; i++) {
            SimplexField field = fields[i];
            if (field != null) {
                value += field.sample(this.noiseLevels[i], x, z, shouldUseNoiseStart) * valueFactor;
            }

            valueFactor *= 2.0;
        }

        return value;
    }

    @Override
    public boolean exotic_worlds$canCarry(WorldFold fold, double scale) {
        for (SimplexField field : this.exotic_worlds$slots.getFields(fold, scale, this.highestFreqInputFactor,
                this.noiseLevels)) {
            if (field != null && !field.canCarry()) {
                return false;
            }
        }

        return true;
    }
}
