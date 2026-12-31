package com.exoticworlds.engine.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.noise.AxisDivisors;
import com.exoticworlds.shape.flat.noise.LapFloor;
import com.exoticworlds.shape.flat.noise.PeriodicLattice;
import com.exoticworlds.shape.flat.noise.PeriodicNoiseSampler;

import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.EVEN;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.ODD;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.UNEVEN;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.X_ONLY;

class ContextKeyedCacheTest {
    private static final long SEED = 0x978L;

    private static final int SAMPLES = 2048;

    private static final double REACH_BLOCKS = 4096.0;

    private static final double STARVED_SCALE = 1.0 / 2048.0;

    private static final double LAYER_SCALE = 0.25;

    private static final double UNEVEN_SCALE = 1.17;

    private static final double DECLARED_SHARE = 1.0;

    private static final double CELL_DIVISOR = 4.0;

    private static final double[][] Y_PARAMS = {{0.0, 0.0}, {1.0, 2.0}, {0.25, -1.0}};

    private static final double UNDECLARED = GenerationFoldContext.UNDECLARED_VERTICAL_SHARE;

    private static final double UNDIVIDED = NoiseConstants.UNDIVIDED;

    private static final Key STARVED_TORUS = new Key(EVEN, SlotAxes.DEFAULT, STARVED_SCALE, DECLARED_SHARE, UNDIVIDED);

    private static final List<Key> KEYS = List.of(
            STARVED_TORUS,
            new Key(X_ONLY, SlotAxes.DEFAULT, STARVED_SCALE, DECLARED_SHARE, UNDIVIDED),
            new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, UNDECLARED, UNDIVIDED),
            new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, DECLARED_SHARE, UNDIVIDED),
            new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, UNDECLARED, CELL_DIVISOR),
            new Key(EVEN, DensityFunctionSlotAxes.SHIFT_B, LAYER_SCALE, UNDECLARED, UNDIVIDED),
            new Key(UNEVEN, SlotAxes.DEFAULT, UNEVEN_SCALE, UNDECLARED, UNDIVIDED));

    private record Key(PeriodicFold fold, SlotAxes axes, double scale, double verticalShare, double divisor) {
        <T> T under(Supplier<T> action) {
            Context getContext = GenerationFoldContext.getContext();
            try (Context.BindingScope bindingScope = getContext.bind(this.fold, this.axes, this.scale, this.verticalShare);
                    Context.DivisorScope divisorScope = getContext.withDivisors(
                            new AxisDivisors(this.divisor, this.divisor))) {
                return action.get();
            }
        }

        Key withScale(double otherScale) {
            return new Key(this.fold, this.axes, otherScale, this.verticalShare, this.divisor);
        }
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Noise(byte[] permutations, double xo, double yo, double zo) {
        static Noise of(Random random) {
            byte[] permutations = new byte[256];
            for (int i = 0; i < permutations.length; i++) {
                permutations[i] = (byte) i;
            }

            for (int i = permutations.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                byte swapped = permutations[i];
                permutations[i] = permutations[j];
                permutations[j] = swapped;
            }

            return new Noise(permutations, random.nextDouble() * 256.0, random.nextDouble() * 256.0,
                    random.nextDouble() * 256.0);
        }

        PeriodicLattice build(PeriodicFold fold) {
            return PeriodicNoiseSampler.lattice(this.permutations, this.xo, this.yo, this.zo, fold,
                    GenerationFoldContext.getContext(), LapFloor.of(fold));
        }

        PeriodicLattice latticeIn(ContextKeyedCache<PeriodicLattice> table, Key key) {
            return key.under(() -> {
                Context context = GenerationFoldContext.getContext();
                PeriodicLattice cached = table.find(key.fold(), context);
                return cached != null ? cached : table.put(key.fold(), context, build(key.fold()));
            });
        }
    }

    @Test
    void aRepeatedKeyHandsBackTheSameLattice() {
        Noise noise = Noise.of(new Random(SEED));
        ContextKeyedCache<PeriodicLattice> table = new ContextKeyedCache<>();
        for (Key key : KEYS) {
            PeriodicLattice first = noise.latticeIn(table, key);
            assertSame(first, noise.latticeIn(table, key), () -> "rebuilt on an unchanged " + key);
        }
    }

    @Test
    void everyKeyFieldBuildsALatticeOfItsOwn() {
        Noise noise = Noise.of(new Random(SEED));
        ContextKeyedCache<PeriodicLattice> table = new ContextKeyedCache<>();
        Key base = new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, DECLARED_SHARE, UNDIVIDED);
        PeriodicLattice baseLattice = noise.latticeIn(table, base);
        List<Key> variants = List.of(
                new Key(ODD, SlotAxes.DEFAULT, LAYER_SCALE, DECLARED_SHARE, UNDIVIDED),
                new Key(EVEN, DensityFunctionSlotAxes.SHIFT_B, LAYER_SCALE, DECLARED_SHARE, UNDIVIDED),
                base.withScale(STARVED_SCALE),
                new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, UNDECLARED, UNDIVIDED),
                new Key(EVEN, SlotAxes.DEFAULT, LAYER_SCALE, DECLARED_SHARE, CELL_DIVISOR));
        for (Key variant : variants) {
            assertNotSame(baseLattice, noise.latticeIn(table, variant), () -> "reused the base lattice for " + variant);
        }
    }

    @Test
    void aTableSampleIsBitIdenticalToAPerCallSample() {
        Random random = new Random(SEED);
        Noise noise = Noise.of(random);
        ContextKeyedCache<PeriodicLattice> table = new ContextKeyedCache<>();
        for (int i = 0; i < SAMPLES; i++) {
            Key key = KEYS.get(random.nextInt(KEYS.size()));
            double[] yParams = Y_PARAMS[random.nextInt(Y_PARAMS.length)];
            double x = (random.nextDouble() * 2.0 - 1.0) * REACH_BLOCKS;
            double y = random.nextInt(384) - 64 + random.nextDouble();
            double z = (random.nextDouble() * 2.0 - 1.0) * REACH_BLOCKS;
            double cached = PeriodicNoiseSampler.sample(noise.latticeIn(table, key), x, y, z, yParams[0], yParams[1]);
            double perCall = PeriodicNoiseSampler.sample(key.under(() -> noise.build(key.fold())), x, y, z, yParams[0],
                    yParams[1]);
            assertEquals(perCall, cached, () -> "sample(" + x + ", " + y + ", " + z + ") under " + key);
        }
    }

    @Test
    void aClearedTableBuildsAnew() {
        Noise noise = Noise.of(new Random(SEED));
        ContextKeyedCache<PeriodicLattice> table = new ContextKeyedCache<>();
        PeriodicLattice first = noise.latticeIn(table, STARVED_TORUS);
        table.clear();
        assertNotSame(first, noise.latticeIn(table, STARVED_TORUS));
    }

    @Test
    void aFullTableDropsTheOldestKey() {
        Noise noise = Noise.of(new Random(SEED));
        ContextKeyedCache<PeriodicLattice> table = new ContextKeyedCache<>();
        PeriodicLattice[] lattices = new PeriodicLattice[ContextKeyedCache.CAPACITY + 1];
        for (int i = 0; i < lattices.length; i++) {
            lattices[i] = noise.latticeIn(table, STARVED_TORUS.withScale(STARVED_SCALE * (i + 1)));
        }

        assertSame(lattices[1], noise.latticeIn(table, STARVED_TORUS.withScale(STARVED_SCALE * 2)),
                "dropped a key newer than the oldest");
        assertNotSame(lattices[0], noise.latticeIn(table, STARVED_TORUS.withScale(STARVED_SCALE)),
                "kept the oldest key past the capacity");
    }
}
