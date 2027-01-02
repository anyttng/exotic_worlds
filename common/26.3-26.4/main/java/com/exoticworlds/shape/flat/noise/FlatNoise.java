package com.exoticworlds.shape.flat.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.feature.noise.NoiseMoment;
import com.exoticworlds.core.feature.noise.NoiseOffset;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.DensityFunctionSlotAxes;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseFeatures;
import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.NoiseRequest;
import com.exoticworlds.engine.noise.OctaveSampler;
import com.exoticworlds.engine.noise.ShiftKind;
import com.exoticworlds.engine.noise.ShiftSampler;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public record FlatNoise(PeriodicFold fold) implements ShapeNoise {
    private static final DensityFunction UNSHIFTED = DensityFunctions.zero();

    @Override
    public DensitySampler compileNoise(FoldedCompileContext context, NoiseRequest request) {
        double verticalShare = GenerationFoldContext.verticalShare(request.xzScale(), request.yScale());
        NoiseMoment moment = new NoiseMoment(this.fold, context.dimension(), request.noise(),
                context.routerFields().getFields(request.noise()), request.stack(), request.xzScale(), verticalShare);
        double[] layerFactors = NoiseFeatures.layerFactors(context.noiseFeatures(), moment);
        NoiseOffset offset = NoiseFeatures.offsetOf(context.noiseFeatures(), context.offsets(), moment);
        PeriodicOctaves octaves = compileOctaves(context.frame(SlotAxes.DEFAULT, verticalShare), request.xzScale(),
                layerFactors, request.stack());
        if (request.shiftX().equals(UNSHIFTED) && request.shiftY().equals(UNSHIFTED)
                && request.shiftZ().equals(UNSHIFTED)) {
            return octavesOrVanilla(context, octaves, request.stack(), request.vanillaXzScale(), request.yScale(),
                    offset);
        }

        DensitySampler shiftX = request.shiftX().compileSampler(context.vanilla());
        DensitySampler shiftY = request.shiftY().compileSampler(context.vanilla());
        DensitySampler shiftZ = request.shiftZ().compileSampler(context.vanilla());
        if (!octaves.isIndexable()) {
            return new VanillaAtFoldSampler(this.fold.getBlockLattice(), request.stack(), request.vanillaXzScale(),
                    request.yScale(), offset, shiftX, shiftY, shiftZ);
        }

        return new ShiftedNoiseSampler(this.fold.getBlockLattice(), octaves, request.stack(), request.xzScale(),
                request.vanillaXzScale(), request.yScale(), offset,
                NoiseFeatures.warpDivisor(context.noiseFeatures(), moment), shiftX, shiftY, shiftZ);
    }

    @Override
    public DensitySampler compileStack(FoldedCompileContext context, NoiseStack stack, double xzScale,
            double yScale) {
        NoiseFrame frame = context.frame(SlotAxes.DEFAULT, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE);
        return octavesOrVanilla(context, compileOctaves(frame, xzScale, null, stack), stack, xzScale, yScale,
                NoiseOffset.NONE);
    }

    private DensitySampler octavesOrVanilla(FoldedCompileContext context, PeriodicOctaves octaves, NoiseStack stack,
            double vanillaXzScale, double yScale, NoiseOffset offset) {
        if (octaves.isIndexable()) {
            return new OctaveSampler(octaves, yScale, offset);
        }

        DensitySampler unshifted = UNSHIFTED.compileSampler(context.vanilla());
        return new VanillaAtFoldSampler(this.fold.getBlockLattice(), stack, vanillaXzScale, yScale, offset, unshifted,
                unshifted, unshifted);
    }

    @Override
    public DensitySampler compileShift(FoldedCompileContext context, Holder<NormalNoise> noise, NoiseStack stack,
            ShiftKind kind) {
        SlotAxes axes = kind.isTransposed() ? DensityFunctionSlotAxes.SHIFT_B : SlotAxes.DEFAULT;
        PeriodicOctaves octaves = compileOctaves(
                context.frame(axes, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE), NoiseConstants.SHIFT_SCALE, null,
                stack);
        return octaves.isIndexable()
                ? new ShiftSampler(octaves, kind.getYScale(), kind.isTransposed())
                : new VanillaShiftAtFoldSampler(this.fold.getBlockLattice(), stack, kind.getYScale(),
                        kind.isTransposed());
    }

    @Override
    public DensitySampler createDistanceSampler(Vec3i point, DistanceMetric metric) {
        return new LatticeDistanceSampler(this.fold.getBlockLattice(), point, metric);
    }

    @Override
    public CompiledOctaves compileContextOctaves(double scale, NoiseStack stack) {
        PeriodicOctaves octaves = compileOctaves(NoiseFrame.UNDECLARED, scale, null, stack);
        return octaves.isIndexable() ? octaves : new VanillaAtFoldOctaves(this.fold.getBlockLattice(), stack, scale);
    }

    private PeriodicOctaves compileOctaves(NoiseFrame frame, double scale, double @Nullable [] layerFactors,
            NoiseStack stack) {
        return PeriodicOctaveSampler.compile(this.fold, frame, scale, layerFactors, stack);
    }

    @Override
    public SimplexField createSimplexField(double scale, SimplexNoise noise) {
        return SimplexLattice.of(this.fold, scale);
    }

    @Override
    public EndIslandField createEndIslandField(SimplexNoise islandNoise) {
        return new PeriodicEndIslands(this.fold.getChunkLattice(), islandNoise);
    }
}
