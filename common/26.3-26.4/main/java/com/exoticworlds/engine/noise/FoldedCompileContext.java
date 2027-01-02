package com.exoticworlds.engine.noise;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.feature.noise.NoiseFeature;
import com.exoticworlds.core.feature.noise.NoiseOffsets;
import com.exoticworlds.accessors.FoldedCompileSource;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;

public record FoldedCompileContext(DensityFunction.CompileContext vanilla, WorldFold fold,
        ResourceKey<LevelStem> dimension, List<NoiseFeature> noiseFeatures, NoiseOffsets offsets,
        NoiseScaleLadder ladder, NoiseRouterFields routerFields, NoiseDivisors divisors) {
    public FoldedCompileContext(DensityFunction.CompileContext vanilla, WorldFold fold,
            ResourceKey<LevelStem> dimension, List<NoiseFeature> noiseFeatures, NoiseOffsets offsets,
            NoiseScaleLadder ladder, NoiseRouterFields routerFields) {
        this(vanilla, fold, dimension, noiseFeatures, offsets, ladder, routerFields,
                NoiseDivisors.UNDIVIDED);
    }

    public NoiseFrame frame(SlotAxes axes, double verticalShare) {
        return new NoiseFrame(axes, this.divisors, verticalShare);
    }

    public static @Nullable FoldedCompileContext of(DensityFunction.CompileContext context) {
        if (!(context instanceof FoldedCompileSource source)) {
            return null;
        }

        FoldedCompileContext folded = source.exotic_worlds$getFoldedCompile();
        if (folded == null) {
            return null;
        }

        NoiseDivisors divisors = GenerationFoldContext.getContext().getDivisors();
        return divisors.equals(folded.divisors)
                ? folded
                : new FoldedCompileContext(folded.vanilla, folded.fold, folded.dimension, folded.noiseFeatures,
                        folded.offsets, folded.ladder, folded.routerFields, divisors);
    }
}
