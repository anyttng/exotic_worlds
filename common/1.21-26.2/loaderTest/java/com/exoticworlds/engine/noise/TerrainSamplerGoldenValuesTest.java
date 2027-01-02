package com.exoticworlds.engine.noise;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_XZ_SCALE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SQUARE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.blockY;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withLiveNoise;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withNoiseOf;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.exoticworlds.accessors.NoiseOriginHolder;
import com.exoticworlds.core.feature.noise.NoiseOffsets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.gen.RouterField;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.shape.cuboid.noise.BoxDivisors;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;
import com.exoticworlds.shape.flat.noise.AxisDivisors;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import net.minecraft.core.Direction;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

class TerrainSamplerGoldenValuesTest {
    private static final int POINTS = 64;
    private static final int FLAT_SPAN_BLOCKS = 2048;
    private static final long FNV_OFFSET = 0xCBF29CE484222325L;
    private static final long FNV_PRIME = 0x100000001B3L;

    private static final double DRAWN_OFFSET = new LegacyRandomSource(SEED).nextDouble();
    private static final boolean IS_DRAWN_AS_FLOAT = (float) DRAWN_OFFSET == DRAWN_OFFSET;

    private static final double Y_SCALE = 0.5;
    private static final double NO_Y_SCALE = 0.0;
    private static final double X_CELL_BLOCKS = 16.0;
    private static final double Z_CELL_BLOCKS = 12.0;
    private static final DensityFunction ZERO = DensityFunctions.zero();
    private static final DensityFunction SHIFT = DensityFunctions.shift(NOISE_DATA);
    private static final DensityFunction SHIFT_A = DensityFunctions.shiftA(NOISE_DATA);
    private static final DensityFunction SHIFT_B = DensityFunctions.shiftB(NOISE_DATA);

    private static final List<DensityFunction> NOISES = live(
            DensityFunctions.noise(NOISE_DATA, CLIMATE_XZ_SCALE, Y_SCALE),
            shifted(CLIMATE_XZ_SCALE, NO_Y_SCALE, SHIFT_A, ZERO, SHIFT_B),
            shifted(CLIMATE_XZ_SCALE, Y_SCALE, ZERO, SHIFT, ZERO),
            shifted(CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B),
            shifted(CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_B, ZERO, SHIFT_A),
            shifted(0.0, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B));

    private static final List<DensityFunction> SHIFTS = live(SHIFT, SHIFT_A, SHIFT_B);

    private static final double UNLAPPABLE_XZ_SCALE = 0x1p-52;
    private static final List<DensityFunction> PAST_THE_LAP_RANGE =
            live(shifted(UNLAPPABLE_XZ_SCALE, Y_SCALE, SHIFT_A, ZERO, SHIFT_B));

    private static final NormalNoise.NoiseParameters UNINDEXABLE =
            new NormalNoise.NoiseParameters(36, DoubleArrayList.of(1.0));
    private static final List<DensityFunction> PAST_THE_CELL_INDEX = List.of(
            withNoiseOf(DensityFunctions.noise(NOISE_DATA, CLIMATE_XZ_SCALE, Y_SCALE), UNINDEXABLE),
            withNoiseOf(shifted(CLIMATE_XZ_SCALE, Y_SCALE, SHIFT_A, SHIFT, SHIFT_B), UNINDEXABLE),
            withNoiseOf(SHIFT, UNINDEXABLE),
            withNoiseOf(SHIFT_A, UNINDEXABLE),
            withNoiseOf(SHIFT_B, UNINDEXABLE));

    private static final List<DensityFunction> BLENDED = List.of(
            new BlendedNoise(new LegacyRandomSource(SEED), 0.25, 0.125, 80.0, 160.0, 8.0),
            new BlendedNoise(new LegacyRandomSource(SEED), 0.25, 0.375, 80.0, 60.0, 8.0),
            new BlendedNoise(new LegacyRandomSource(SEED), 1.0E9, 0.125, 1.0E9, 160.0, 8.0));

    private static final List<DensityFunction> END_ISLANDS = List.of(DensityFunctions.endIslands(SEED));

    private static final List<WorldFold> FLAT_WORLDS = List.of(SQUARE,
            WorldFolds.of(ShapeFixtures.cylinder(Direction.Axis.X, 32)),
            WorldFolds.of(ShapeFixtures.latticeTorus(32, 32, 5)));

    private static final List<WorldFold> END_WORLDS = List.of(EndIslandFixture.TORUS, EndIslandFixture.CYLINDER,
            WorldFolds.of(ShapeFixtures.latticeTorus(256, 192, 21)));

    private static final CuboidAtlas ATLAS =
            CuboidAtlas.of(3, 5, 2, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);

    private static final CuboidAtlas END_ATLAS =
            CuboidAtlas.of(96, 80, 112, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);

    private interface Sampler {
        double sample(Context context, int blockX, int blockY, int blockZ);
    }

    private static final PerlinNoise OCTAVES =
            PerlinNoise.create(new LegacyRandomSource(SEED), -6, DoubleArrayList.of(1.0, 0.0, 1.0));

    private static final PerlinSimplexNoise SIMPLEX =
            new PerlinSimplexNoise(new LegacyRandomSource(SEED), List.of(-2, -1, 0));

    private static final List<Sampler> STACKS = List.of(
            (context, blockX, blockY, blockZ) -> OCTAVES.getValue(blockX, blockY, blockZ),
            (context, blockX, blockY, blockZ) -> SIMPLEX.getValue(blockX, blockZ, true),
            (context, blockX, blockY, blockZ) -> SIMPLEX.getValue(blockX, blockZ, false));

    private static List<DensityFunction> live(DensityFunction... functions) {
        return List.of(functions).stream().map(DensityFunctionFixture::withLiveNoise).toList();
    }

    private static DensityFunction shifted(double xzScale, double yScale, DensityFunction shiftX,
            DensityFunction shiftY, DensityFunction shiftZ) {
        return new DensityFunctions.ShiftedNoise(shiftX, shiftY, shiftZ, xzScale, yScale,
                new DensityFunction.NoiseHolder(NOISE_DATA));
    }

    private static List<Sampler> samplers(List<DensityFunction> functions) {
        return functions.stream().<Sampler>map(function -> (context, blockX, blockY, blockZ) -> function
                .compute(new DensityFunction.SinglePointContext(blockX, blockY, blockZ))).toList();
    }

    @Test
    void noiseOnAFlatShapeKeepsItsValues() {
        assertEquals(drawnAt(0x890BBB242B769AD5L, 0x35535C548CC63BD4L), flat(FLAT_WORLDS, samplers(NOISES)));
    }

    @Test
    void noiseTheLatticeCannotCarryKeepsItsValues() {
        assertEquals(drawnAt(0x2844730E901D8BE6L, 0xD3181BE24FC1BD65L),
                flat(FLAT_WORLDS, samplers(PAST_THE_LAP_RANGE)));
    }

    @Test
    void noisePastTheCellIndexKeepsItsValues() {
        assertEquals(drawnAt(0x38031BF7755D2D0EL, 0x67C30664067744C7L),
                flat(FLAT_WORLDS, samplers(PAST_THE_CELL_INDEX)));
    }

    @Test
    void shiftsOnAFlatShapeKeepTheirValues() {
        assertEquals(drawnAt(0x8C62E00B7EA32008L, 0xA3D368808E9C1A27L), flat(FLAT_WORLDS, samplers(SHIFTS)));
    }

    @Test
    void blendedNoiseOnAFlatShapeKeepsItsValues() {
        assertEquals(drawnAt(0x21667D90A587EAD8L, 0xCA61D1ECFDE67B94L), flat(FLAT_WORLDS, samplers(BLENDED)));
    }

    @Test
    void endIslandsOnAFlatShapeKeepTheirValues() {
        assertEquals(0x01E738DED9A1D225L, flat(END_WORLDS, samplers(END_ISLANDS)));
    }

    @Test
    void aFrameDividedIntoCellsKeepsItsValuesOnAFlatShape() {
        DensityFunction.NoiseHolder noise = liveHolder();
        List<Sampler> divided = samplers(NOISES.subList(0, 1)).stream().<Sampler>map(
                sampler -> (context, blockX, blockY, blockZ) -> {
                    try (Context.DivisorScope scope = context.withDivisors(
                            new AxisDivisors(X_CELL_BLOCKS, Z_CELL_BLOCKS))) {
                        return sampler.sample(context, blockX, blockY, blockZ);
                    }
                }).toList();
        Sampler turned = (context, blockX, blockY, blockZ) -> ContextScaledNoise.sampleWrapped(context.getFold(),
                DensityFunctionSlotAxes.SHIFT_B, noise, blockZ, blockX, blockY, CLIMATE_XZ_SCALE, CLIMATE_XZ_SCALE,
                GenerationFoldContext.UNDECLARED_VERTICAL_SHARE);
        assertEquals(drawnAt(0xFD67CDF95EF87A22L, 0x3CA6E6CC95D684A8L),
                flat(FLAT_WORLDS, List.of(divided.getFirst(), turned)));
    }

    @Test
    void compactedNoiseKeepsItsValuesOnceItsOriginIsStamped() {
        NormalNoise noise = NormalNoise.create(new LegacyRandomSource(SEED), CLIMATE_NOISE_DATA.value());
        DensityFunction.NoiseHolder holder = new DensityFunction.NoiseHolder(CLIMATE_NOISE_DATA, noise);
        List<DensityFunction> functions = List.of(
                new DensityFunctions.Noise(holder, CLIMATE_XZ_SCALE, NO_Y_SCALE),
                new DensityFunctions.ShiftedNoise(withLiveNoise(SHIFT_A), ZERO, withLiveNoise(SHIFT_B),
                        CLIMATE_XZ_SCALE, NO_Y_SCALE, holder));
        long unstamped = flat(FLAT_WORLDS, samplers(functions.subList(0, 1)));
        ((NoiseOriginHolder) (Object) noise).exotic_worlds$setNoiseOrigin(NoiseOrigin.of(
                List.of(CompactBiomes.FEATURE), LevelStem.OVERWORLD, CLIMATE_NOISE_DATA,
                Set.of(RouterField.TEMPERATURE), new NoiseOffsets()));

        assertEquals(drawnAt(0xAA00EC7A8E8054C4L, 0xE8BDE7EF927D38E8L), unstamped);
        assertEquals(drawnAt(0x1A5BF520B2820660L, 0xD1C20B9C3B17A1E1L), flat(FLAT_WORLDS, samplers(functions)));
    }

    @Test
    void anOctaveStackReadOnItsOwnKeepsItsValues() {
        assertEquals(drawnAt(0xACB1693238A2ABA3L, 0xDE13D68B693E4225L), flat(FLAT_WORLDS, STACKS));
        assertEquals(drawnAt(0x64E534262F3DBF07L, 0xD94DB84E320A6E54L), cuboid(ATLAS, STACKS));
    }

    @Test
    void noiseOnACuboidKeepsItsValues() {
        assertEquals(drawnAt(0x06A0F50AD4587747L, 0x2FF688E9814BE062L), cuboid(ATLAS, samplers(NOISES)));
    }

    @Test
    void shiftsOnACuboidKeepTheirValues() {
        assertEquals(drawnAt(0x2FD2113E3E37DF6CL, 0xAFAC0B1CF0F5634CL), cuboid(ATLAS, samplers(SHIFTS)));
    }

    @Test
    void blendedNoiseOnACuboidKeepsItsValues() {
        assertEquals(drawnAt(0x39ABB9A4CB998803L, 0xF1EC48B5F9110F05L), cuboid(ATLAS, samplers(BLENDED)));
    }

    @Test
    void endIslandsOnACuboidKeepTheirValues() {
        assertEquals(0xE6F7C3CD40EE8125L, cuboid(END_ATLAS, samplers(END_ISLANDS)));
    }

    @Test
    void aFrameDividedIntoCellsKeepsItsValuesOnACuboid() {
        BoxDivisors divisors = new BoxDivisors(X_CELL_BLOCKS, Z_CELL_BLOCKS, X_CELL_BLOCKS);
        List<Sampler> divided = samplers(NOISES.subList(0, 2)).stream().<Sampler>map(
                sampler -> (context, blockX, blockY, blockZ) -> {
                    try (Context.DivisorScope scope = context.withDivisors(divisors)) {
                        return sampler.sample(context, blockX, blockY, blockZ);
                    }
                }).toList();
        assertEquals(drawnAt(0x7FF1D989620F0F0EL, 0x6D6C29A6E8079E38L), cuboid(ATLAS, divided));
    }

    private static long drawnAt(long doublePrecision, long floatPrecision) {
        return IS_DRAWN_AS_FLOAT ? floatPrecision : doublePrecision;
    }

    private static DensityFunction.NoiseHolder liveHolder() {
        return new DensityFunction.NoiseHolder(NOISE_DATA,
                NormalNoise.create(new LegacyRandomSource(SEED), NOISE_DATA.value()));
    }

    private static long flat(List<WorldFold> worlds, List<Sampler> samplers) {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        for (WorldFold fold : worlds) {
            for (Sampler sampler : samplers) {
                for (int i = 0; i < POINTS; i++) {
                    hash = mix(hash, sample(fold, sampler, flatBlock(random), blockY(random), flatBlock(random)));
                }
            }
        }

        return hash;
    }

    private static long cuboid(CuboidAtlas atlas, List<Sampler> samplers) {
        long hash = FNV_OFFSET;
        Random random = new Random(SEED);
        WorldFold fold = CuboidFixtures.cuboidFold(atlas);
        for (Sampler sampler : samplers) {
            for (CuboidFace face : atlas.faces()) {
                for (int i = 0; i < POINTS; i++) {
                    hash = mix(hash, sample(fold, sampler, face.blockX(random.nextInt(face.widthBlocks())),
                            blockY(random), face.blockZ(random.nextInt(face.depthBlocks()))));
                }
            }
        }

        return hash;
    }

    private static double sample(WorldFold fold, Sampler sampler, int blockX, int blockY, int blockZ) {
        Supplier<Double> sample = () -> sampler.sample(GenerationFoldContext.getContext(), blockX, blockY, blockZ);
        return GenerationFoldContext.withFold(fold, sample);
    }

    private static int flatBlock(Random random) {
        return random.nextInt(FLAT_SPAN_BLOCKS) - FLAT_SPAN_BLOCKS / 2;
    }

    private static long mix(long hash, double value) {
        return (hash ^ Double.doubleToRawLongBits(value)) * FNV_PRIME;
    }
}
