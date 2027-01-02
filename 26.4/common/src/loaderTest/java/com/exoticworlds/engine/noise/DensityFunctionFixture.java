package com.exoticworlds.engine.noise;

import java.util.List;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.feature.noise.NoiseOffsets;
import com.exoticworlds.accessors.FoldedCompileSource;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctionCompiler;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.op.upscale.Upscaler;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class DensityFunctionFixture {
    public static final long SEED = 0x0153EL;

    static {
        StartupRegistrations.options();
    }

    private static final int WORLD_HEIGHT_BLOCKS = 384;
    private static final int LOWEST_Y = -64;
    private static final int SEA_LEVEL = 63;

    private static final int FIRST_OCTAVE = -6;

    public static final Holder<NormalNoise> NOISE_DATA =
            Holder.direct(NormalNoise.createParity(FIRST_OCTAVE, 1.0, 1.0, 1.0));

    public static final int CLIMATE_FIRST_OCTAVE = -10;

    public static final DoubleList CLIMATE_AMPLITUDES = DoubleArrayList.of(1.5, 0.0, 1.0);

    public static final double CLIMATE_XZ_SCALE = 0.25;

    public static final Holder<NormalNoise> CLIMATE_NOISE_DATA =
            Holder.direct(NormalNoise.createParity(CLIMATE_FIRST_OCTAVE, CLIMATE_AMPLITUDES));

    public static final PeriodicFold SQUARE =
            PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-16, 16, -16, 16)));

    public static final PeriodicFold RECTANGULAR =
            PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-16, 16, -8, 8)));

    public static final List<PeriodicFold> WORLDS = List.of(SQUARE, RECTANGULAR);

    private static final DensityFunction.CompileContext SEEDED = new DensityFunction.CompileContext() {
        private final Upscaler.Cache upscalerCache = new Upscaler.Cache();

        private final VerticalAnchor.Context verticalAnchors =
                new VerticalAnchor.Context(LOWEST_Y, WORLD_HEIGHT_BLOCKS, SEA_LEVEL);

        @Override
        public Noise createNoiseSampler(Holder<NormalNoise> parameters) {
            return parameters.value().create(new LegacyRandomSource(SEED));
        }

        @Override
        public RandomSource createRandom(Identifier seed) {
            return new LegacyRandomSource(SEED);
        }

        @Override
        @Deprecated
        @SuppressWarnings("InlineMeSuggester")
        public RandomSource createEndIslandRandom() {
            return new LegacyRandomSource(SEED);
        }

        @Override
        public Upscaler.Cache upscalerCache() {
            return this.upscalerCache;
        }

        @Override
        public VerticalAnchor.Context verticalAnchors() {
            return this.verticalAnchors;
        }
    };

    public static DensitySampler compile(DensityFunction function, WorldFold fold) {
        return compileFolded(function, fold, NoiseScaleLadder.NONE);
    }

    public static DensitySampler compileVanilla(DensityFunction function) {
        return new DensityFunctionCompiler(SEEDED).getSampler(function);
    }

    public static DensitySampler compileSeparated(DensityFunction function, WorldFold fold) {
        return compileFolded(function, fold, ladderOf(function, fold));
    }

    private static DensitySampler compileFolded(DensityFunction function, WorldFold fold, NoiseScaleLadder ladder) {
        return new DensityFunctionCompiler(foldedContext(fold, ladder).vanilla()).getSampler(function);
    }

    public static FoldedCompileContext foldedContext(WorldFold fold) {
        return foldedContext(fold, NoiseScaleLadder.NONE);
    }

    private static FoldedCompileContext foldedContext(WorldFold fold, NoiseScaleLadder ladder) {
        FoldedSeeded context = new FoldedSeeded();
        FoldedCompileContext folded = new FoldedCompileContext(context, fold, LevelStem.OVERWORLD,
                StartupRegistrations.noiseFeaturesFor(fold.getOptions()), new NoiseOffsets(), ladder,
                NoiseRouterFields.NONE);
        context.exotic_worlds$setFoldedCompile(folded);
        return folded;
    }

    public static NoiseScaleLadder ladderOf(DensityFunction function, WorldFold fold) {
        return NoiseScaleLadder.of(fold, List.of(function), SEEDED);
    }

    public static float sample(DensitySampler sampler, int x, int y, int z) {
        return sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, x, y, z);
    }

    public static int blockIn(Random random, WrapDomain domain) {
        return domain.lowerBound + random.nextInt(domain.domainLength);
    }

    public static int blockY(Random random) {
        return LOWEST_Y + random.nextInt(WORLD_HEIGHT_BLOCKS);
    }

    private static final class FoldedSeeded implements DensityFunction.CompileContext, FoldedCompileSource {
        private @Nullable FoldedCompileContext folded;

        @Override
        public Noise createNoiseSampler(Holder<NormalNoise> parameters) {
            return SEEDED.createNoiseSampler(parameters);
        }

        @Override
        public RandomSource createRandom(Identifier seed) {
            return SEEDED.createRandom(seed);
        }

        @Override
        @Deprecated
        @SuppressWarnings({"InlineMeSuggester", "deprecation"})
        public RandomSource createEndIslandRandom() {
            return SEEDED.createEndIslandRandom();
        }

        @Override
        public Upscaler.Cache upscalerCache() {
            return SEEDED.upscalerCache();
        }

        @Override
        public VerticalAnchor.Context verticalAnchors() {
            return SEEDED.verticalAnchors();
        }

        @Override
        public @Nullable FoldedCompileContext exotic_worlds$getFoldedCompile() {
            return this.folded;
        }

        @Override
        public void exotic_worlds$setFoldedCompile(FoldedCompileContext context) {
            this.folded = context;
        }
    }

    private DensityFunctionFixture() {
    }
}
