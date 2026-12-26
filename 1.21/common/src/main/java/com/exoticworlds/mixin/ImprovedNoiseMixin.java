package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.IndexableNoise;
import com.exoticworlds.accessors.WrappedImprovedNoise;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.PeriodicLattices;
import com.exoticworlds.engine.noise.cuboid.CuboidOctaves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

@Mixin(ImprovedNoise.class)
public class ImprovedNoiseMixin implements IndexableNoise, WrappedImprovedNoise {
    @Shadow
    @Final
    private byte[] p;

    @Shadow
    @Final
    public double xo;

    @Shadow
    @Final
    public double yo;

    @Shadow
    @Final
    public double zo;

    @Unique
    private final PeriodicLattices exotic_worlds$lattices = new PeriodicLattices();

    @Unique
    private final ContextKeyedCache<CuboidOctaves> exotic_worlds$cuboidOctaves = new ContextKeyedCache<>();

    @WrapMethod(method = "noise(DDDDD)D")
    private double exotic_worlds$periodicNoise(double x, double y, double z, double yScale, double yFudge, Operation<Double> original) {
        Context context = GenerationFoldContext.wrappedContext();
        if (context == null) {
            return original.call(x, y, z, yScale, yFudge);
        }

        return exotic_worlds$sampleWrapped(context, x, y, z, yScale, yFudge);
    }

    @Override
    public double exotic_worlds$sampleWrapped(Context context, double x, double y, double z, double yScale,
            double yFudge) {
        CuboidAtlas atlas = context.getCuboidAtlasInDefaultFrame();
        if (atlas != null) {
            return exotic_worlds$cuboidOctaves(context, atlas).sample(x, y, z, yScale, yFudge);
        }

        return this.exotic_worlds$lattices.sample(this.p, this.xo, this.yo, this.zo, context.getFold(),
                context, x, y, z, yScale, yFudge);
    }

    @Override
    public boolean exotic_worlds$isIndexable(Context context) {
        WorldFold fold = context.getWrappedFold();
        return fold == null || context.getCuboidAtlasInDefaultFrame() != null
                || this.exotic_worlds$lattices.isIndexable(this.p, this.xo, this.yo, this.zo, fold, context);
    }

    @Unique
    private CuboidOctaves exotic_worlds$cuboidOctaves(Context context, CuboidAtlas atlas) {
        WorldFold fold = context.getFold();
        CuboidOctaves cached = this.exotic_worlds$cuboidOctaves.find(fold, context);
        return cached != null
                ? cached
                : this.exotic_worlds$cuboidOctaves.put(fold, context, CuboidOctaves.compile(atlas,
                        context.getHorizontalScale(), context.getBoxDivisors(), (ImprovedNoise) (Object) this));
    }
}
