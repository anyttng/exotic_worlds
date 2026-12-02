package com.exoticworlds.compat.biolith;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.worldgen.LevelClimateCompression;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.PeriodicLattices;

import net.minecraft.core.QuartPos;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

public final class ReplacementNoiseFold {
    private static final double OPEN_SIMPLEX_FLAT_AMPLITUDE = 1.971;

    private static final double OPEN_SIMPLEX_VOLUME_AMPLITUDE = 1.489;

    private static final double OPEN_SIMPLEX_ROW_RATE = 0.667;

    private static final double OPEN_SIMPLEX_COLUMN_RATE = 0.707;

    private static final int FLAT_QUART_Y = 0;

    private static final double NO_Y_SCALE = 0.0;

    private static final double NO_FUDGE = 0.0;

    private static final double BLOCKS_PER_QUART = 4.0;

    private final double[] weights;

    private final int[] horizontalScaleSlots;

    private final int[] verticalScaleSlots;

    private volatile @Nullable Lattices lattices;

    private volatile @Nullable Compression compression;

    public ReplacementNoiseFold(double... weights) {
        this(weights, IntStream.range(0, weights.length).toArray(), IntStream.range(0, weights.length).toArray());
    }

    public ReplacementNoiseFold(double[] weights, int[] horizontalScaleSlots, int[] verticalScaleSlots) {
        this.weights = weights.clone();
        this.horizontalScaleSlots = horizontalScaleSlots.clone();
        this.verticalScaleSlots = verticalScaleSlots.clone();
    }

    public double sum(WorldFold fold, long seed, double[] scaleQuarts, int quartX, int quartZ,
            DensityFunction temperature) {
        return sum(fold, compression(fold, temperature), seed, scaleQuarts, quartX, quartZ);
    }

    public double sum(WorldFold fold, long seed, double[] scaleQuarts, int quartX, int quartY, int quartZ,
            DensityFunction temperature) {
        return sum(fold, compression(fold, temperature), seed, scaleQuarts, quartX, quartY, quartZ);
    }

    double sum(WorldFold fold, double factor, long seed, double[] scaleQuarts, int quartX, int quartZ) {
        return sum(fold, factor, seed, scaleQuarts, quartX, FLAT_QUART_Y, quartZ, OPEN_SIMPLEX_FLAT_AMPLITUDE);
    }

    double sum(WorldFold fold, double factor, long seed, double[] scaleQuarts, int quartX, int quartY,
            int quartZ) {
        return sum(fold, factor, seed, scaleQuarts, quartX, quartY, quartZ, OPEN_SIMPLEX_VOLUME_AMPLITUDE);
    }

    double compression(WorldFold fold, DensityFunction temperature) {
        Compression held = this.compression;
        if (held != null && held.temperature() == temperature && held.fold().equals(fold)) {
            return held.factor();
        }

        double factor = LevelClimateCompression.factor(fold, temperature);
        this.compression = new Compression(fold, temperature, factor);
        return factor;
    }

    private double sum(WorldFold fold, double factor, long seed, double[] scaleQuarts, int quartX, int quartY,
            int quartZ, double amplitude) {
        Context context = GenerationFoldContext.getContext();
        Lattices resolved = latticesFor(seed);
        double x = QuartPos.toBlock(quartX);
        double y = QuartPos.toBlock(quartY);
        double z = QuartPos.toBlock(quartZ);
        double sum = 0.0;
        for (int octave = 0; octave < this.weights.length; octave++) {
            ImprovedNoise noise = resolved.noises()[octave];
            double horizontalQuarts = scaleQuarts[this.horizontalScaleSlots[octave]] * OPEN_SIMPLEX_ROW_RATE / factor;
            double scale = 1.0 / (horizontalQuarts * BLOCKS_PER_QUART);
            double verticalQuarts = scaleQuarts[this.verticalScaleSlots[octave]] * OPEN_SIMPLEX_COLUMN_RATE / factor;
            double verticalScale = 1.0 / (verticalQuarts * BLOCKS_PER_QUART);
            try (Context.ScaleScope scope = context.withScale(scale)) {
                sum += this.weights[octave] * resolved.lattices()[octave].sample(noise.p, noise.xo, noise.yo,
                        noise.zo, fold, context, x, PerlinNoise.wrap(y * verticalScale), z, NO_Y_SCALE, NO_FUDGE);
            }
        }

        return sum * amplitude;
    }

    private Lattices latticesFor(long seed) {
        Lattices held = this.lattices;
        if (held != null && held.seed() == seed) {
            return held;
        }

        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(seed));
        ImprovedNoise[] noises = new ImprovedNoise[this.weights.length];
        PeriodicLattices[] octaveLattices = new PeriodicLattices[this.weights.length];
        for (int octave = 0; octave < noises.length; octave++) {
            noises[octave] = new ImprovedNoise(random);
            octaveLattices[octave] = new PeriodicLattices();
        }

        Lattices built = new Lattices(seed, noises, octaveLattices);
        this.lattices = built;
        return built;
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Lattices(long seed, ImprovedNoise[] noises, PeriodicLattices[] lattices) {
    }

    private record Compression(WorldFold fold, DensityFunction temperature, double factor) {
    }
}
