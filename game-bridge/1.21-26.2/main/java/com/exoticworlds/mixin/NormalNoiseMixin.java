package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.NoiseHalfHolder;
import com.exoticworlds.accessors.NoiseOriginHolder;
import com.exoticworlds.accessors.NoiseScaleRungs;
import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.NoiseOrigin;

import it.unimi.dsi.fastutil.doubles.Double2DoubleMap;
import it.unimi.dsi.fastutil.doubles.Double2DoubleMaps;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@Mixin(NormalNoise.class)
public class NormalNoiseMixin implements NoiseOriginHolder, NoiseScaleRungs, WrappedNormalNoise {
    @Shadow
    @Final
    private PerlinNoise first;

    @Shadow
    @Final
    private PerlinNoise second;

    @Unique
    private volatile NoiseOrigin exotic_worlds$noiseOrigin = NoiseOrigin.NONE;

    @Unique
    private volatile Double2DoubleMap exotic_worlds$scaleRungs = Double2DoubleMaps.EMPTY_MAP;

    @Unique
    private final ContextKeyedCache<NoiseField> exotic_worlds$fields = new ContextKeyedCache<>();

    @Override
    public NoiseOrigin exotic_worlds$getNoiseOrigin() {
        return this.exotic_worlds$noiseOrigin;
    }

    @Override
    public void exotic_worlds$setNoiseOrigin(NoiseOrigin origin) {
        this.exotic_worlds$noiseOrigin = origin;
        ((NoiseHalfHolder) (Object) this.first).exotic_worlds$setNoiseOrigin(origin, false);
        ((NoiseHalfHolder) (Object) this.second).exotic_worlds$setNoiseOrigin(origin, true);
        this.exotic_worlds$fields.clear();
    }

    @Override
    public Double2DoubleMap exotic_worlds$getScaleRungs() {
        return this.exotic_worlds$scaleRungs;
    }

    @Override
    public void exotic_worlds$setScaleRungs(Double2DoubleMap rungs) {
        this.exotic_worlds$scaleRungs = rungs;
    }

    @Override
    public double exotic_worlds$sampleWrapped(Context generation, double x, double y, double z) {
        return exotic_worlds$getField(generation).sample(generation, x, y, z);
    }

    @Override
    public NoiseField exotic_worlds$getField(Context context) {
        WorldFold fold = context.getFold();
        NoiseField cached = this.exotic_worlds$fields.find(fold, context);
        return cached != null
                ? cached
                : this.exotic_worlds$fields.put(fold, context, ShapeMechanics.of(fold).getNoise()
                        .compileNoise(context, (NormalNoise) (Object) this));
    }
}
