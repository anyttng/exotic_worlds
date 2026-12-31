package com.exoticworlds.engine.noise;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_XZ_SCALE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SQUARE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.blockY;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.compile;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.foldedContext;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.sample;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.generator.NoiseFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class TerrainSamplerGoldenValuesTest {
    private static final int POINTS = 64;
    private static final int FLAT_SPAN_BLOCKS = 2048;
    private static final long FNV_OFFSET = 0xCBF29CE484222325L;
    private static final long FNV_PRIME = 0x100000001B3L;

    private static final double DRAWN_OFFSET = new LegacyRandomSource(SEED).nextDouble();
    private static final boolean IS_DRAWN_AS_FLOAT = (float) DRAWN_OFFSET == DRAWN_OFFSET;

    private static final double Y_SCALE = 0.5;
    private static final double NO_Y_SCALE = 0.0;
    private static final DensityFunction ZERO = DensityFunctions.zero();
    private static final DensityFunction SHIFT = DensityFunctions.shift(NOISE_DATA);
    private static final DensityFunction SHIFT_A = DensityFunctions.shiftA(NOISE_DATA);
    private static final DensityFunction SHIFT_B = DensityFunctions.shiftB(NOISE_DATA);

    private static final DensityFunction PLAIN = noise(CLIMATE_XZ_SCALE, Y_SCALE, ZERO, ZERO, ZERO);
    private static final DensityFunction WARPED = noise(CLIMATE_XZ_SCALE, NO_Y_SCALE, SHIFT_A, ZERO, SHIFT_B);
    private static final DensityFunction RAISED = noise(CLIMATE_XZ_SCALE, Y_SCALE, ZERO, SHIFT, ZERO);
    private static final DensityFunction WARPED_AND_RAISED =
            noise(CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B);
    private static final DensityFunction UNPAIRED = noise(CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_B, ZERO, SHIFT_A);
    private static final DensityFunction UNSCALED = noise(0.0, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B);

    private static final double UNLAPPABLE_XZ_SCALE = 0x1p-52;
    private static final DensityFunction PAST_THE_LAP_RANGE =
            noise(UNLAPPABLE_XZ_SCALE, Y_SCALE, SHIFT_A, ZERO, SHIFT_B);

    private static final int UNINDEXABLE_OCTAVE = 32;
    private static final Holder<NormalNoise> UNINDEXABLE_NOISE =
            Holder.direct(NormalNoise.createParity(UNINDEXABLE_OCTAVE, 1.0));
    private static final List<DensityFunction> UNINDEXABLE = List.of(
            new NoiseFunction(UNINDEXABLE_NOISE, CLIMATE_XZ_SCALE, Y_SCALE, ZERO, ZERO, ZERO),
            new NoiseFunction(UNINDEXABLE_NOISE, CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B),
            DensityFunctions.shift(UNINDEXABLE_NOISE),
            DensityFunctions.shiftA(UNINDEXABLE_NOISE),
            DensityFunctions.shiftB(UNINDEXABLE_NOISE));

    private static final Vec3i POINT = new Vec3i(37, 70, 101);
    private static final DensityFunction DISTANCE = DensityFunctions.distanceToPoint(POINT, DistanceMetric.EUCLIDEAN);

    private static final List<WorldFold> FLAT_WORLDS = List.of(SQUARE,
            WorldFolds.of(ShapeFixtures.cylinder(Direction.Axis.X, 32)),
            WorldFolds.of(ShapeFixtures.latticeTorus(32, 32, 5)));

    private static final double CELL_Y_SCALE = 0.7;
    private static final DensityFunction CELL_SPREAD = noise(1.0, CELL_Y_SCALE, ZERO, ZERO, ZERO);

    private static final CuboidAtlas ATLAS =
            CuboidAtlas.of(3, 5, 2, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);

    private static DensityFunction noise(double xzScale, double yScale, DensityFunction shiftX, DensityFunction shiftY,
            DensityFunction shiftZ) {
        return new NoiseFunction(NOISE_DATA, xzScale, yScale, shiftX, shiftY, shiftZ);
    }

    @Test
    void noiseOnAFlatShapeKeepsItsValues() {
        assertEquals(drawnAt(0x53A5858E0C2BDC2DL, 0x4ABB89E5C7B68294L),
                flat(List.of(PLAIN, WARPED, RAISED, WARPED_AND_RAISED, UNPAIRED, UNSCALED)));
    }

    @Test
    void noiseTheLatticeCannotCarryKeepsItsValues() {
        assertEquals(drawnAt(0x4C67D6D05DA217EEL, 0x831B758F4AB55E23L),
                flat(List.of(PAST_THE_LAP_RANGE)));
    }

    @Test
    void noisePastTheCellIndexKeepsItsValues() {
        assertEquals(drawnAt(0xC2F7951ED6E3ADEFL, 0x3ADBC7FDB9CAB16FL),
                flat(UNINDEXABLE));
    }

    @Test
    void shiftsOnAFlatShapeKeepTheirValues() {
        assertEquals(drawnAt(0x5E662B2DEB528E6CL, 0x65743E06E112F60CL),
                flat(List.of(SHIFT, SHIFT_A, SHIFT_B)));
    }

    @Test
    void distanceOnAFlatShapeKeepsItsValues() {
        assertEquals(0x7D402DADA9E97027L, flat(List.of(DISTANCE)));
    }

    @Test
    void noiseOnACuboidKeepsItsValues() {
        assertEquals(drawnAt(0xF584FAE9211053FFL, 0x6166E49DC433E8F3L),
                cuboid(List.of(PLAIN, WARPED, RAISED, WARPED_AND_RAISED, UNPAIRED, UNSCALED)));
    }

    @Test
    void shiftsOnACuboidKeepTheirValues() {
        assertEquals(drawnAt(0x4FE0524C35E10753L, 0x1AD1A948409E7379L),
                cuboid(List.of(SHIFT, SHIFT_A, SHIFT_B)));
    }

    @Test
    void distanceOnACuboidKeepsItsValues() {
        assertEquals(0x64D74D13701AD5D0L, cuboid(List.of(DISTANCE)));
    }

    @Test
    void aquiferCellsOnAFlatShapeKeepTheirValues() {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        for (WorldFold fold : FLAT_WORLDS) {
            AquiferCells cells = aquiferCells(fold);
            for (int i = 0; i < POINTS; i++) {
                hash = mixCells(hash, cells, flatBlock(random), blockY(random), flatBlock(random));
            }
        }

        assertEquals(drawnAt(0xA2F8470907E7BE21L, 0xDA7250870AB42D04L), hash);
    }

    @Test
    void aquiferCellsOnACuboidKeepTheirValues() {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        AquiferCells cells = aquiferCells(CuboidFixtures.cuboidFold(ATLAS));
        for (CuboidFace face : ATLAS.faces()) {
            for (int i = 0; i < POINTS; i++) {
                hash = mixCells(hash, cells, face.blockX(random.nextInt(face.widthBlocks())), blockY(random),
                        face.blockZ(random.nextInt(face.depthBlocks())));
            }
        }

        assertEquals(drawnAt(0x62D656DB72BCAC97L, 0x00AEA9F9A172A152L), hash);
    }

    private static AquiferCells aquiferCells(WorldFold fold) {
        return AquiferCells.compile(foldedContext(fold),
                new Aquifer.Config(ZERO, ZERO, CELL_SPREAD, CELL_SPREAD, ZERO, ZERO));
    }

    private static long mixCells(long hash, AquiferCells cells, int blockX, int cellY, int blockZ) {
        return mix(mix(hash, cells.level(blockX, cellY, blockZ)), cells.type(blockX, cellY, blockZ));
    }

    private static long drawnAt(long doublePrecision, long floatPrecision) {
        return IS_DRAWN_AS_FLOAT ? floatPrecision : doublePrecision;
    }

    private static long flat(List<DensityFunction> functions) {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        for (WorldFold fold : FLAT_WORLDS) {
            for (DensityFunction function : functions) {
                DensitySampler sampler = compile(function, fold);
                for (int i = 0; i < POINTS; i++) {
                    hash = mix(hash, sample(sampler, flatBlock(random), blockY(random), flatBlock(random)));
                }
            }
        }

        return hash;
    }

    private static long cuboid(List<DensityFunction> functions) {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        WorldFold fold = CuboidFixtures.cuboidFold(ATLAS);
        for (DensityFunction function : functions) {
            DensitySampler sampler = compile(function, fold);
            for (CuboidFace face : ATLAS.faces()) {
                for (int i = 0; i < POINTS; i++) {
                    hash = mix(hash, sample(sampler, face.blockX(random.nextInt(face.widthBlocks())), blockY(random),
                            face.blockZ(random.nextInt(face.depthBlocks()))));
                }
            }
        }

        return hash;
    }

    private static int flatBlock(Random random) {
        return random.nextInt(FLAT_SPAN_BLOCKS) - FLAT_SPAN_BLOCKS / 2;
    }

    private static long mix(long hash, float value) {
        return (hash ^ Float.floatToRawIntBits(value)) * FNV_PRIME;
    }
}
