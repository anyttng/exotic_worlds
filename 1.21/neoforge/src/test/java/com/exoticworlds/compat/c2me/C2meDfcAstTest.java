package com.exoticworlds.compat.c2me;

import com.exoticworlds.accessors.ScaledShiftedNoise;
import com.exoticworlds.compat.worldgen.ShiftedNoiseFold;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.feature.compactbiomes.ClimateCompression;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_AMPLITUDES;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_FIRST_OCTAVE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_XZ_SCALE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.RECTANGULAR;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SQUARE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.WORLDS;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.blockIn;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.blockY;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withClimateNoise;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withLiveNoise;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withNoiseOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import com.ishland.c2me.opts.dfc.common.ast.binary.AddNode;
import com.ishland.c2me.opts.dfc.common.ast.binary.MulNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.ConstantNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.CoordinateNode;
import com.ishland.c2me.opts.dfc.common.ast.misc.DelegateNode;
import com.ishland.c2me.opts.dfc.common.ast.noise.DFTWeirdScaledSamplerNode;
import com.ishland.c2me.opts.dfc.common.ast.noise.GenericShiftedNoiseNode;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class C2meDfcAstTest {
    private static final int PERIODICITY_SAMPLES = 32;

    private static final int SAMPLE_X = 137;
    private static final int SAMPLE_Y = 61;
    private static final int SAMPLE_Z = -211;

    private static final double XZ_SCALE = 0.7;
    private static final double Y_SCALE = 0.3;
    private static final double SHIFT_X = 3.0;
    private static final double SHIFT_Y = 7.0;
    private static final String RARITY_VALUE_MAPPER =
            "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler$RarityValueMapper";
    private static final double SHIFT_Z = -5.0;

    private static final double FLAT_Y_SCALE = 0.0;

    private static final boolean SHIFTS_SCALED = true;

    private static final double MULTIPLIER = 1.3;

    private static final double OFFSET = -0.2;

    private static final boolean CLIMATE_FIELD = true;

    private static final int GRID_SAMPLES = 16;

    private static final float UNLAPPABLE_SHIFT = 1.01F;

    private static final double UNLAPPABLE_XZ_SCALE = 0x1p-52;

    private static final double UNINDEXABLE_XZ_SCALE = 0x1p-25;

    private static final float LAPPABLE_SHIFT = 0.982F;

    private static final int UNINDEXABLE_FIRST_OCTAVE = 88;

    private static final NormalNoise.NoiseParameters UNINDEXABLE_PARAMETERS =
            new NormalNoise.NoiseParameters(UNINDEXABLE_FIRST_OCTAVE, 1.0);

    @Test
    void noiseFoldsToTheSameSample() {
        assertFoldMatchesVanilla(withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE)));
    }

    @Test
    void shiftedNoiseCarriesEveryShift() {
        assertFoldMatchesVanilla(withShiftY(withLiveNoise(DensityFunctions.shiftedNoise2d(
                DensityFunctions.constant(SHIFT_X), DensityFunctions.constant(SHIFT_Z), XZ_SCALE, NOISE_DATA))));
    }

    @Test
    void aWarpPastTheLapRangeFoldsToTheSameSample() {
        assertFoldMatchesVanilla(withLiveNoise(DensityFunctions.shiftedNoise2d(
                DensityFunctions.constant(UNLAPPABLE_SHIFT), DensityFunctions.constant(UNLAPPABLE_SHIFT),
                UNLAPPABLE_XZ_SCALE, NOISE_DATA)));
    }

    @Test
    void aWarpedNoiseWhosePeriodOverflowsTheCellIndexFoldsToTheSameSample() {
        assertFoldMatchesVanilla(withNoiseOf(DensityFunctions.shiftedNoise2d(
                DensityFunctions.zero(), DensityFunctions.constant(LAPPABLE_SHIFT), UNINDEXABLE_XZ_SCALE, NOISE_DATA),
                UNINDEXABLE_PARAMETERS));
    }

    @Test
    void aNoiseWhosePeriodOverflowsTheCellIndexFoldsToTheSameSample() {
        assertFoldMatchesVanilla(withNoiseOf(
                DensityFunctions.noise(NOISE_DATA, UNINDEXABLE_XZ_SCALE, UNINDEXABLE_XZ_SCALE),
                UNINDEXABLE_PARAMETERS));
    }

    @Test
    void climateShapedShiftedNoiseFoldsToTheSameSample() {
        assertCorrectionIsLive(SQUARE);
        assertFoldMatchesVanillaOverGrid(withClimateNoise(DensityFunctions.shiftedNoise2d(
                DensityFunctions.constant(SHIFT_X), DensityFunctions.constant(SHIFT_Z),
                CLIMATE_XZ_SCALE, CLIMATE_NOISE_DATA)), SQUARE);
    }

    @Test
    void compactedShiftedNoiseIsPeriodicInBothAxes() {
        assertCorrectionIsLive(SQUARE);
        DensityFunction source = withClimateNoise(DensityFunctions.shiftedNoise2d(
                DensityFunctions.constant(SHIFT_X), DensityFunctions.constant(SHIFT_Z),
                CLIMATE_XZ_SCALE, CLIMATE_NOISE_DATA));
        AstNode folded = GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(source));
        Random random = new Random(SEED);
        int xWidthBlocks = SQUARE.getBlockDomain(Direction.Axis.X).domainLength;
        int zWidthBlocks = SQUARE.getBlockDomain(Direction.Axis.Z).domainLength;

        for (int i = 0; i < PERIODICITY_SAMPLES; i++) {
            int x = blockIn(random, SQUARE.getBlockDomain(Direction.Axis.X));
            int y = blockY(random);
            int z = blockIn(random, SQUARE.getBlockDomain(Direction.Axis.Z));

            assertEquals(sampleFolded(folded, x, y, z), sampleFolded(folded, x + xWidthBlocks, y, z),
                    "x lap at (" + x + ", " + y + ", " + z + ")");
            assertEquals(sampleFolded(folded, x, y, z), sampleFolded(folded, x, y, z + zWidthBlocks),
                    "z lap at (" + x + ", " + y + ", " + z + ")");
        }
    }

    @Test
    void climateShapedNoiseFoldsToTheSameSample() {
        assertCorrectionIsLive(SQUARE);
        assertFoldMatchesVanillaOverGrid(
                withClimateNoise(DensityFunctions.noise(CLIMATE_NOISE_DATA, CLIMATE_XZ_SCALE, FLAT_Y_SCALE)),
                SQUARE);
    }

    @Test
    void shiftFoldsToTheSameSample() {
        assertFoldMatchesVanilla(withLiveNoise(DensityFunctions.shift(NOISE_DATA)));
    }

    @Test
    void shiftAKeepsTheConstantInSlotY() {
        assertFoldMatchesVanilla(withLiveNoise(DensityFunctions.shiftA(NOISE_DATA)));
    }

    @Test
    void shiftBSwapsTheAxesAndZeroesSlotZ() {
        assertFoldMatchesVanilla(withLiveNoise(DensityFunctions.shiftB(NOISE_DATA)));
    }

    @Test
    void everyCompiledShiftFunctionIsPeriodicInBothAxes() {
        Random random = new Random(SEED);
        for (DensityFunction source : List.of(
                withLiveNoise(DensityFunctions.shift(NOISE_DATA)),
                withLiveNoise(DensityFunctions.shiftA(NOISE_DATA)),
                withLiveNoise(DensityFunctions.shiftB(NOISE_DATA)))) {
            for (WorldFold worldFold : WORLDS) {
                AstNode folded = GenerationFoldContext.withRouterBuild(worldFold, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(source));
                int xWidthBlocks = worldFold.getBlockDomain(Direction.Axis.X).domainLength;
                int zWidthBlocks = worldFold.getBlockDomain(Direction.Axis.Z).domainLength;

                for (int i = 0; i < PERIODICITY_SAMPLES; i++) {
                    int x = blockIn(random, worldFold.getBlockDomain(Direction.Axis.X));
                    int y = blockY(random);
                    int z = blockIn(random, worldFold.getBlockDomain(Direction.Axis.Z));

                    assertEquals(sampleFolded(folded, x, y, z), sampleFolded(folded, x + xWidthBlocks, y, z),
                            "x lap of " + source + " in " + worldFold + " at (" + x + ", " + y + ", " + z + ")");
                    assertEquals(sampleFolded(folded, x, y, z), sampleFolded(folded, x, y, z + zWidthBlocks),
                            "z lap of " + source + " in " + worldFold + " at (" + x + ", " + y + ", " + z + ")");
                }
            }
        }
    }

    @Test
    void scaledShiftsFoldToTheSameSample() {
        assertScaledShiftedFoldMatchesVanilla(SHIFTS_SCALED);
    }

    @Test
    void unscaledShiftsFoldToTheSameSample() {
        assertScaledShiftedFoldMatchesVanilla(!SHIFTS_SCALED);
    }

    @Test
    void foreignTypeHoldingAnUnfoldedNoiseIsReported() {
        DensityFunction source = scaledShiftedNoise(SHIFTS_SCALED);
        AstNode produced = new AddNode(new MulNode(unfoldedNoiseNode(), new ConstantNode(MULTIPLIER)),
                new ConstantNode(OFFSET));

        assertTrue(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
    }

    @Test
    void gameTypeOverAnUnfoldedNoiseIsNotReported() {
        DensityFunction source = DensityFunctions.add(DensityFunctions.zero(), DensityFunctions.zero());
        AstNode produced = new AddNode(unfoldedNoiseNode(), new ConstantNode(OFFSET));

        assertFalse(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
    }

    @Test
    void unknownDensityFunctionIsPassedThrough() {
        DensityFunction source = DensityFunctions.constant(1.0);
        AstNode produced = new ConstantNode(1.0);

        assertEquals(produced, C2meDfcAst.fold(source, produced));
    }

    @Test
    void wrapperEntryKeepsTheInnerNoiseFolded() {
        assertFoldMatchesVanilla(new DensityFunctions.HolderHolder(
                Holder.direct(withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE)))));
    }

    @Test
    void unexpectedNodeShapeFailsTheCompile() {
        DensityFunction source = withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE));

        assertThrows(IllegalStateException.class, () -> GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(),
                () -> C2meDfcAst.fold(source, new ConstantNode(0.0))));
    }

    @Test
    void routerThatWrapsNothingIsNotFolded() {
        DensityFunction source = withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE));

        AstNode produced = McToAst.toAst(source);

        assertFalse(produced instanceof C2meFoldedNoiseNode,
                "a router built for a generator that wraps nothing must carry no toroidal node");
    }

    @Test
    void caveSamplerOnARouterThatWrapsNothingKeepsTheCompiledNode() {
        assertInstanceOf(DFTWeirdScaledSamplerNode.class, McToAst.toAst(caveSampler()),
                "a router that wraps nothing has no fold to keep in one place, so the sampler must stay compiled");
    }

    @Test
    void caveSamplerOnAWrappedRouterDelegatesToTheFoldedBody() {
        assertInstanceOf(DelegateNode.class,
                GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(caveSampler())),
                "a compiled sampler on a wrapped router skips the rarity fold of the vanilla body");
    }

    @Test
    void blendDensityOverAFoldedNoiseIsNotReported() {
        DensityFunction source = DensityFunctions.blendDensity(
                withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE)));

        AstNode produced = GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(source));

        assertInstanceOf(C2meFoldedNoiseNode.class, produced,
                "blend_density hands its input's node straight back, so the fixture proves nothing otherwise");
        assertFalse(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
    }

    @Test
    void unknownSourceIsReportedOnce() {
        DensityFunction source = DensityFunctions.constant(1.0);
        AstNode produced = unfoldedNoiseNode();

        assertTrue(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
        assertFalse(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
    }

    @Test
    void routerThatFoldsNothingReportsNothing() {
        assertFalse(C2meDfcAst.tryRecordMiss(DensityFunctions.blendAlpha(), unfoldedNoiseNode(), null));
    }

    @Test
    void newRouterReportsTheSourceAgain() {
        DensityFunction source = DensityFunctions.yClampedGradient(0, 1, 0.0, 1.0);
        AstNode produced = unfoldedNoiseNode();

        assertTrue(C2meDfcAst.tryRecordMiss(source, produced, SQUARE));
        assertTrue(C2meDfcAst.tryRecordMiss(source, produced, RECTANGULAR));
    }

    private static DensityFunction caveSampler() {
        try {
            Class<?> mapper = Class.forName(RARITY_VALUE_MAPPER);
            Method factory = DensityFunctions.class.getMethod("weirdScaledSampler", DensityFunction.class,
                    Holder.class, mapper);
            Object type1 = mapper.getEnumConstants()[0];
            return withLiveNoise((DensityFunction) factory.invoke(null, DensityFunctions.constant(SHIFT_Y), NOISE_DATA,
                    type1));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void assertScaledShiftedFoldMatchesVanilla(boolean isShiftScaled) {
        ScaledShiftedStandIn source = scaledShiftedNoise(isShiftScaled);
        AstNode folded = GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(),
                () -> C2meDfcAst.fold(source, c2meTreeOf(source)));
        AddNode offset = assertInstanceOf(AddNode.class, folded);
        MulNode multiplied = assertInstanceOf(MulNode.class, offset.left);
        Random random = new Random(SEED);

        for (int i = 0; i < GRID_SAMPLES; i++) {
            int x = blockIn(random, SQUARE.getBlockDomain(Direction.Axis.X));
            int y = blockY(random);
            int z = blockIn(random, SQUARE.getBlockDomain(Direction.Axis.Z));
            DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(x, y, z);

            double vanilla = GenerationFoldContext.withFold(SQUARE, () -> source.compute(at));
            double compiled = GenerationFoldContext.withFold(SQUARE,
                    () -> sampleFolded(multiplied, x, y, z) + evaluate(offset.right, x, y, z));

            assertEquals(vanilla, compiled, "at (" + x + ", " + y + ", " + z + ")");
        }
    }

    private static ScaledShiftedStandIn scaledShiftedNoise(boolean isShiftScaled) {
        return (ScaledShiftedStandIn) withLiveNoise(new ScaledShiftedStandIn(new DensityFunction.NoiseHolder(NOISE_DATA),
                DensityFunctions.constant(SHIFT_X), DensityFunctions.constant(SHIFT_Z), XZ_SCALE, isShiftScaled,
                MULTIPLIER, OFFSET));
    }

    private static AstNode c2meTreeOf(ScaledShiftedStandIn source) {
        AstNode scale = new ConstantNode(source.scale());
        AstNode shiftX = McToAst.toAst(source.shiftX());
        AstNode shiftZ = McToAst.toAst(source.shiftZ());
        AstNode inputX = source.isShiftScaled()
                ? new MulNode(new AddNode(CoordinateNode.AXIS_X, shiftX), scale)
                : new AddNode(new MulNode(CoordinateNode.AXIS_X, scale), shiftX);
        AstNode inputZ = source.isShiftScaled()
                ? new MulNode(new AddNode(CoordinateNode.AXIS_Z, shiftZ), scale)
                : new AddNode(new MulNode(CoordinateNode.AXIS_Z, scale), shiftZ);

        return new AddNode(new MulNode(new GenericShiftedNoiseNode(inputX, new ConstantNode(0.0), inputZ,
                source.noise()), new ConstantNode(source.multiplier())), new ConstantNode(source.offset()));
    }

    private static AstNode unfoldedNoiseNode() {
        return McToAst.toAst(withLiveNoise(DensityFunctions.noise(NOISE_DATA, XZ_SCALE, Y_SCALE)));
    }

    private static void assertCorrectionIsLive(WorldFold fold) {
        double compression = ClimateCompression.factor(fold, CLIMATE_FIELD, CLIMATE_AMPLITUDES,
                Math.pow(2.0, CLIMATE_FIRST_OCTAVE), CLIMATE_XZ_SCALE, FLAT_Y_SCALE / CLIMATE_XZ_SCALE);

        assertTrue(compression > 1.0,
                "the climate fixture sits outside the compressed regime in " + fold + ", so the case proves nothing");
    }

    private static void assertFoldMatchesVanillaOverGrid(DensityFunction source, WorldFold fold) {
        AstNode folded = GenerationFoldContext.withRouterBuild(fold, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(source));
        Random random = new Random(SEED);

        for (int i = 0; i < GRID_SAMPLES; i++) {
            int x = blockIn(random, fold.getBlockDomain(Direction.Axis.X));
            int y = blockY(random);
            int z = blockIn(random, fold.getBlockDomain(Direction.Axis.Z));
            DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(x, y, z);

            double vanilla = GenerationFoldContext.withFold(fold, () -> source.compute(at));
            double compiled = GenerationFoldContext.withFold(fold,
                    () -> sampleFolded(folded, x, y, z));

            assertEquals(vanilla, compiled, "at (" + x + ", " + y + ", " + z + ") in " + fold);
        }
    }

    private static void assertFoldMatchesVanilla(DensityFunction source) {
        AstNode folded = GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(source));
        DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(SAMPLE_X, SAMPLE_Y, SAMPLE_Z);

        double vanilla = GenerationFoldContext.withFold(SQUARE, () -> source.compute(at));
        double compiled = GenerationFoldContext.withFold(SQUARE,
                () -> sampleFolded(folded, SAMPLE_X, SAMPLE_Y, SAMPLE_Z));

        assertEquals(vanilla, compiled);
    }

    private static double sampleFolded(AstNode folded, int x, int y, int z) {
        AstNode node = folded;
        double amplitude = 1.0;
        if (node instanceof MulNode amplified) {
            amplitude = evaluate(amplified.right, x, y, z);
            node = amplified.left;
        }

        C2meFoldedNoiseNode fold = assertInstanceOf(C2meFoldedNoiseNode.class, node);
        double slotX = evaluate(fold.slotX, x, y, z);
        double slotY = evaluate(fold.slotY, x, y, z);
        double slotZ = evaluate(fold.slotZ, x, y, z);
        double sample = fold.isWarped()
                ? ContextScaledNoise.sampleWrappedWarped(fold.worldFold, fold.noise, x, slotY, z, slotX, slotZ,
                        fold.warpDivisor, fold.horizontalScale, fold.vanillaScale, fold.verticalShare)
                : ContextScaledNoise.sampleWrapped(fold.worldFold, fold.slotAxes, fold.noise, slotX, slotY, slotZ,
                        fold.horizontalScale, fold.vanillaScale, fold.verticalShare);

        return sample * amplitude;
    }

    private static double evaluate(AstNode node, int x, int y, int z) {
        return switch (node) {
            case ConstantNode constant -> constant.getValue();
            case CoordinateNode coordinate -> switch (coordinate.axis) {
                case X -> x;
                case Y -> y;
                case Z -> z;
            };
            case MulNode mul -> evaluate(mul.left, x, y, z) * evaluate(mul.right, x, y, z);
            case AddNode add -> evaluate(add.left, x, y, z) + evaluate(add.right, x, y, z);
            default -> throw new IllegalStateException("no interpreter for " + node.getClass().getName());
        };
    }

    private static DensityFunction withShiftY(DensityFunction function) {
        DensityFunction zero = DensityFunctions.zero();

        return function.mapAll(input -> input == zero ? DensityFunctions.constant(SHIFT_Y) : input);
    }

    private record ScaledShiftedStandIn(DensityFunction.NoiseHolder noise, DensityFunction shiftX,
            DensityFunction shiftZ, double scale, boolean isShiftScaled, double multiplier, double offset)
            implements DensityFunction, ScaledShiftedNoise {
        @Override
        public DensityFunction.NoiseHolder exotic_worlds$getNoise() {
            return this.noise;
        }

        @Override
        public double exotic_worlds$getScale() {
            return this.scale;
        }

        @Override
        public boolean exotic_worlds$isShiftScaled() {
            return this.isShiftScaled;
        }

        @Override
        public double compute(DensityFunction.FunctionContext context) {
            GenerationFoldContext.Context generation = Objects.requireNonNull(GenerationFoldContext.wrappedContext());
            ShiftedNoiseFold fold = ShiftedNoiseFold.of(this);
            return fold.sample(generation, context.blockX(), context.blockZ(), this.shiftX.compute(context),
                    this.shiftZ.compute(context), fold.warpDivisor(generation.getFold())) * this.multiplier
                    + this.offset;
        }

        @Override
        public void fillArray(double[] densities, DensityFunction.ContextProvider contextProvider) {
            contextProvider.fillAllDirectly(densities, this);
        }

        @Override
        public DensityFunction mapAll(DensityFunction.Visitor visitor) {
            return visitor.apply(new ScaledShiftedStandIn(visitor.visitNoise(this.noise), this.shiftX.mapAll(visitor),
                    this.shiftZ.mapAll(visitor), this.scale, this.isShiftScaled, this.multiplier, this.offset));
        }

        @Override
        public double minValue() {
            return -this.maxValue();
        }

        @Override
        public double maxValue() {
            return this.noise.maxValue();
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException();
        }
    }
}
