package com.exoticworlds.shape.cuboid.noise;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_XZ_SCALE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.MIN_CHUNK_X;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.MIN_CHUNK_Z;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.carried;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.cuboidFold;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.edgeBlocks;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.pointBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class CuboidShiftedNoiseTest {
    private static final int SAMPLES = 64;
    private static final int Y = 37;
    private static final double BLOCK_CENTER = 0.5;
    private static final double EDGE_STEP_ALLOWANCE = 2.0;
    private static final double MIN_WARPED_SHARE = 0.9;
    private static final double CONSTANT_SHIFT = 0.7;

    private static final Holder<NormalNoise.NoiseParameters> SHIFT_DATA =
            Holder.direct(new NormalNoise.NoiseParameters(-2, 1.0, 1.0));

    private static final Holder<NormalNoise.NoiseParameters> OTHER_DATA =
            Holder.direct(new NormalNoise.NoiseParameters(-3, 1.0, 1.0));

    private static final DensityFunction.NoiseHolder SHIFT_NOISE = live(SHIFT_DATA);

    private static final DensityFunction.NoiseHolder OTHER_NOISE = live(OTHER_DATA);

    private static final DensityFunction.NoiseHolder FIELD_NOISE = live(NOISE_DATA);

    private static final DensityFunction SHIFT_A = DensityFunctions.shiftA(SHIFT_DATA);

    private static final DensityFunction SHIFT_B = DensityFunctions.shiftB(SHIFT_DATA);

    private static final DensityFunction UNWARPED = warped(DensityFunctions.zero(), DensityFunctions.zero());

    private static final DensityFunction WARPED = warped(SHIFT_A, SHIFT_B);

    private static final DensityFunction CACHED_WARPED =
            warped(DensityFunctions.cache2d(SHIFT_A), DensityFunctions.cache2d(SHIFT_B));

    private static final List<DensityFunction> UNTURNABLE = List.of(
            warped(DensityFunctions.constant(CONSTANT_SHIFT), DensityFunctions.constant(CONSTANT_SHIFT)),
            warped(SHIFT_A, SHIFT_A),
            warped(SHIFT_B, SHIFT_A),
            warped(SHIFT_A, DensityFunctions.zero()),
            warped(SHIFT_A, DensityFunctions.shiftB(OTHER_DATA)),
            warped(DensityFunctions.mul(SHIFT_A, DensityFunctions.constant(CONSTANT_SHIFT)), SHIFT_B));

    private static final CuboidAtlas[] ATLASES = {
            CuboidAtlas.of(3, 5, 2, MIN_CHUNK_X, MIN_CHUNK_Z),
            CuboidAtlas.of(16, 24, 40, MIN_CHUNK_X, MIN_CHUNK_Z)};

    private static DensityFunction.NoiseHolder live(Holder<NormalNoise.NoiseParameters> data) {
        return new DensityFunction.NoiseHolder(data, NormalNoise.create(new LegacyRandomSource(SEED), data.value()));
    }

    private static DensityFunction warped(DensityFunction shiftX, DensityFunction shiftZ) {
        return bound(DensityFunctions.shiftedNoise2d(shiftX, shiftZ, CLIMATE_XZ_SCALE, NOISE_DATA));
    }

    private static DensityFunction bound(DensityFunction function) {
        return function.mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction input) {
                return input;
            }

            @Override
            public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
                if (noise.noiseData() == SHIFT_DATA) {
                    return SHIFT_NOISE;
                }

                return noise.noiseData() == OTHER_DATA ? OTHER_NOISE : FIELD_NOISE;
            }
        });
    }

    private static double sample(DensityFunction function, WorldFold fold, int x, int y, int z) {
        DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(x, y, z);
        return GenerationFoldContext.withFold(fold, () -> function.compute(at));
    }

    private static double sampleAt(DensityFunction function, WorldFold fold, double[] flat) {
        return sample(function, fold, Mth.floor(flat[0]), Y, Mth.floor(flat[1]));
    }

    @Test
    void warpedNoiseStepsSmoothlyAcrossEveryEdge() {
        assertStepsSmoothly(WARPED);
    }

    @Test
    void shiftBStepsSmoothlyAcrossEveryEdge() {
        assertStepsSmoothly(bound(SHIFT_B));
    }

    private static void assertStepsSmoothly(DensityFunction function) {
        Random random = new Random(SEED);
        for (CuboidAtlas atlas : ATLASES) {
            WorldFold fold = cuboidFold(atlas);
            double largestStep = EDGE_STEP_ALLOWANCE * largestStepInside(function, fold, atlas, random);
            for (CuboidEdge edge : atlas.edges()) {
                assertStepsSmoothly(function, fold, atlas, edge, largestStep, random);
            }
        }
    }

    private static double largestStepInside(DensityFunction function, WorldFold fold, CuboidAtlas atlas,
            Random random) {
        double largest = 0.0;
        for (CuboidFace face : atlas.faces()) {
            for (int i = 0; i < SAMPLES; i++) {
                int x = face.blockX(random.nextInt(face.widthBlocks() - 1));
                int z = face.blockZ(random.nextInt(face.depthBlocks() - 1));
                double value = sample(function, fold, x, Y, z);
                largest = Math.max(largest, Math.abs(value - sample(function, fold, x + 1, Y, z)));
                largest = Math.max(largest, Math.abs(value - sample(function, fold, x, Y, z + 1)));
            }
        }

        return largest;
    }

    private static void assertStepsSmoothly(DensityFunction function, WorldFold fold, CuboidAtlas atlas,
            CuboidEdge edge, double largestStep, Random random) {
        CuboidFace first = CuboidFixtures.face(atlas, edge.first());
        for (int i = 0; i < SAMPLES; i++) {
            double along = random.nextInt(edgeBlocks(first, edge.firstSide())) + BLOCK_CENTER;
            double inside = sampleAt(function, fold, pointBy(first, edge.firstSide(), along, -BLOCK_CENTER));
            double across = sampleAt(function, fold,
                    carried(edge.transform(), pointBy(first, edge.firstSide(), along, BLOCK_CENTER)));
            assertTrue(Math.abs(inside - across) < largestStep,
                    "step " + Math.abs(inside - across) + " from " + edge.first() + " to " + edge.second());
        }
    }

    @Test
    void theShiftPairOfOneNoiseWarpsTheSample() {
        Random random = new Random(SEED);
        for (CuboidAtlas atlas : ATLASES) {
            WorldFold fold = cuboidFold(atlas);
            int moved = 0;
            for (int i = 0; i < SAMPLES; i++) {
                double[] block = blockOn(atlas, random);
                double value = sampleAt(WARPED, fold, block);
                assertEquals(value, sampleAt(CACHED_WARPED, fold, block));
                if (value != sampleAt(UNWARPED, fold, block)) {
                    moved++;
                }
            }

            assertTrue(moved > SAMPLES * MIN_WARPED_SHARE, moved + " samples moved");
        }
    }

    @Test
    void aPairThatDoesNotTurnAsAVectorLeavesTheSampleInPlace() {
        Random random = new Random(SEED);
        for (CuboidAtlas atlas : ATLASES) {
            WorldFold fold = cuboidFold(atlas);
            for (DensityFunction function : UNTURNABLE) {
                for (int i = 0; i < SAMPLES; i++) {
                    double[] block = blockOn(atlas, random);
                    assertEquals(sampleAt(UNWARPED, fold, block), sampleAt(function, fold, block));
                }
            }
        }
    }

    private static double[] blockOn(CuboidAtlas atlas, Random random) {
        CuboidFace face = atlas.faces().get(random.nextInt(atlas.faces().size()));
        return new double[] {
                face.blockX(random.nextInt(face.widthBlocks())),
                face.blockZ(random.nextInt(face.depthBlocks()))};
    }
}
