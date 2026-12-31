package com.exoticworlds.engine.noise;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.compileSeparated;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.ladderOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class NoiseScalePairTest {
    private static final int FIRST_OCTAVE = -10;

    private static final Holder<NormalNoise> NOISE_DATA =
            Holder.direct(NormalNoise.createParity(FIRST_OCTAVE, 1.0, 0.25));

    private static final double NEAR_SCALE = 0.75;

    private static final double FAR_SCALE = 0.73;

    private static final double FLAT = 0.0;

    private static final double WIDE_SCALE = 2.0;

    private static final double NARROW_SCALE = 1.0;

    private static final int TINY_HALF_CHUNKS = 16;

    private static final int HUGE_HALF_CHUNKS = 256;

    private static final int GRID_STEPS = 64;

    private static final int SAMPLE_Y = 64;

    private static final double OCEAN_GAP = 0.025;

    private static final double RUNG_DELTA = 1.0E-12;

    static List<PeriodicFold> worlds() {
        return List.of(torus(TINY_HALF_CHUNKS), torus(HUGE_HALF_CHUNKS));
    }

    @ParameterizedTest
    @MethodSource("worlds")
    void twoScalesOfOneNoiseDriftApartAcrossTheLap(PeriodicFold fold) {
        DensityFunction gap = DensityFunctions.add(
                DensityFunctions.noise(NOISE_DATA, NEAR_SCALE, FLAT),
                DensityFunctions.mul(DensityFunctions.noise(NOISE_DATA, FAR_SCALE, FLAT),
                        DensityFunctions.constant(-1.0F)));
        DensitySampler sampler = compileSeparated(gap, fold);

        int lower = fold.getBlockLattice().getX().lowerBound;
        int widthBlocks = fold.getBlockLattice().getX().domainLength;
        int stepBlocks = widthBlocks / GRID_STEPS;
        double widest = 0.0;
        for (int i = 0; i < GRID_STEPS; i++) {
            for (int j = 0; j < GRID_STEPS; j++) {
                float value = DensityFunctionFixture.sample(sampler, lower + i * stepBlocks, SAMPLE_Y, lower + j * stepBlocks);
                widest = Math.max(widest, Math.abs(value));
            }
        }

        assertTrue(widest > OCEAN_GAP, "widest gap between scales " + NEAR_SCALE + " and " + FAR_SCALE
                + " on a " + widthBlocks + "-block lap: " + widest);
    }

    @Test
    void scalesThatAlreadyKeepApartAreLeftAsTheyAre() {
        PeriodicFold fold = torus(HUGE_HALF_CHUNKS);
        DensityFunction pair = DensityFunctions.add(DensityFunctions.noise(NOISE_DATA, WIDE_SCALE, FLAT),
                DensityFunctions.noise(NOISE_DATA, NARROW_SCALE, FLAT));
        NoiseScaleLadder ladder = ladderOf(pair, fold);

        assertEquals(WIDE_SCALE, ladder.getSeparated(NOISE_DATA, WIDE_SCALE));
        assertEquals(NARROW_SCALE, ladder.getSeparated(NOISE_DATA, NARROW_SCALE));
    }

    static List<Arguments> rungs() {
        return List.of(
                arguments(PeriodicFolds.of(ShapeFixtures.torus(32, 24)), 16.0 / 3.0, 8.0),
                arguments(PeriodicFolds.of(ShapeFixtures.latticeTorus(32, 24, 7)), 16.0 / 3.0, 8.0),
                arguments(PeriodicFolds.of(ShapeFixtures.torus(512)), 0.75, 0.875),
                arguments(PeriodicFolds.of(ShapeFixtures.cylinder(Direction.Axis.X, 40)), 3.2, 4.8),
                arguments(PeriodicFolds.of(ShapeFixtures.cylinder(Direction.Axis.Z, 40)), 3.2, 4.8),
                arguments(CuboidFixtures.cuboidFold(CuboidAtlas.of(24, 16, 40, CuboidFixtures.MIN_CHUNK_X,
                        CuboidFixtures.MIN_CHUNK_Z)), 4.0, 8.0));
    }

    @ParameterizedTest
    @MethodSource("rungs")
    void collidingScalesTakeTheRungsOfTheShape(WorldFold fold, double farRung, double nearRung) {
        DensityFunction pair = DensityFunctions.add(DensityFunctions.noise(NOISE_DATA, NEAR_SCALE, FLAT),
                DensityFunctions.noise(NOISE_DATA, FAR_SCALE, FLAT));
        NoiseScaleLadder ladder = ladderOf(pair, fold);

        assertEquals(farRung, ladder.getSeparated(NOISE_DATA, FAR_SCALE), RUNG_DELTA);
        assertEquals(nearRung, ladder.getSeparated(NOISE_DATA, NEAR_SCALE), RUNG_DELTA);
    }

    private static PeriodicFold torus(int halfChunks) {
        return PeriodicFolds.of(
                ShapeFixtures.torus(ShapeFixtures.loopedBounds(-halfChunks, halfChunks, -halfChunks, halfChunks)));
    }
}
