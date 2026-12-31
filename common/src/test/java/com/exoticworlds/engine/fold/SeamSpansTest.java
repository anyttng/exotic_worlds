package com.exoticworlds.engine.fold;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;


import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.ODD_BOUNDS;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.SQUARE;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.UNEVEN_BOUNDS;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.X_ONLY_BOUNDS;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

class SeamSpansTest {
    private static final long SEED = 0x5EA45L;
    private static final int SAMPLES = 800;
    private static final int LAPS = 16;

    private static final PeriodicFold EVEN = torus(SQUARE);
    private static final PeriodicFold ODD = torus(ODD_BOUNDS);
    private static final PeriodicFold UNEVEN = torus(UNEVEN_BOUNDS);
    private static final PeriodicFold X_ONLY = PeriodicFolds.of(ShapeFixtures.cylinder(X_ONLY_BOUNDS));

    private static final List<PeriodicFold> FOLDS = List.of(EVEN, ODD, UNEVEN, X_ONLY, PeriodicFolds.NOOP);

    private static final PeriodicFold SKEWED = PeriodicFolds.of(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(64), 5));

    private static PeriodicFold torus(WorldLoopBounds bounds) {
        return PeriodicFolds.of(ShapeFixtures.torus(bounds));
    }

    private record Axis(boolean looped, int lower, int widthBlocks) {
        static Axis of(AxisBounds bounds) {
            return switch (bounds) {
                case AxisBounds.Looped looped -> new Axis(true, looped.getMinBlock(), looped.getWidthChunks() * CoordinateConstants.CHUNK_WIDTH_BLOCKS);
                case AxisBounds.Unbounded() -> new Axis(false, 0, 0);
            };
        }

        int sampleBlock(Random random) {
            int reachBlocks = 3 * (this.looped ? Math.min(this.widthBlocks, 16_000) : 16_000);
            return random.nextInt(2 * reachBlocks + 1) - reachBlocks;
        }

        int wrap(int coord) {
            return this.looped ? this.lower + Math.floorMod(coord - this.lower, this.widthBlocks) : coord;
        }

        boolean isOver(int coord) {
            return this.looped && (coord < this.lower || coord >= this.lower + this.widthBlocks);
        }

        boolean spansNaive(int min, int max) {
            return this.looped && 2 * Math.abs((long) max - min) > this.widthBlocks;
        }

        boolean containsOnLattice(long min, long max, long coord) {
            for (int laps = -LAPS; laps <= LAPS; laps++) {
                long shifted = coord + (long) laps * this.widthBlocks;
                if (shifted >= min && shifted <= max) {
                    return true;
                }
            }

            return false;
        }
    }

    private static Axis xAxis(PeriodicFold fold) {
        return Axis.of(fold.getBounds().x());
    }

    private static Axis zAxis(PeriodicFold fold) {
        return Axis.of(fold.getBounds().z());
    }

    private static BoundingBox sampleRegion(Random random, PeriodicFold fold) {
        Axis x = xAxis(fold);
        Axis z = zAxis(fold);
        int minX = x.sampleBlock(random);
        int minZ = z.sampleBlock(random);
        int minY = random.nextInt(320) - 64;
        return new BoundingBox(
                minX, minY, minZ,
                minX + random.nextInt(2 * (x.looped() ? Math.min(x.widthBlocks(), 16_000) : 16_000) + 1),
                minY + random.nextInt(32),
                minZ + random.nextInt(2 * (z.looped() ? Math.min(z.widthBlocks(), 16_000) : 16_000) + 1));
    }

    private static BoundingBox sampleWrappedCornerRegion(Random random, PeriodicFold fold) {
        Axis x = xAxis(fold);
        Axis z = zAxis(fold);
        int x1 = x.wrap(x.sampleBlock(random));
        int x2 = x.wrap(x.sampleBlock(random));
        int z1 = z.wrap(z.sampleBlock(random));
        int z2 = z.wrap(z.sampleBlock(random));
        int minY = random.nextInt(320) - 64;
        return new BoundingBox(
                Math.min(x1, x2), minY, Math.min(z1, z2),
                Math.max(x1, x2), minY + random.nextInt(32), Math.max(z1, z2));
    }

    private static String in(WorldFold fold) {
        return "in " + fold;
    }

    @Test
    void crossesSeamIsTheDoubledWidthTestOnEitherHorizontalAxis() {
        Random random = new Random(SEED);
        for (PeriodicFold fold : FOLDS) {
            for (int i = 0; i < SAMPLES; i++) {
                BoundingBox region = sampleRegion(random, fold);
                boolean expected = xAxis(fold).spansNaive(region.minX(), region.maxX())
                        || zAxis(fold).spansNaive(region.minZ(), region.maxZ());
                assertEquals(expected, SeamSpans.isCrossingSeam(fold, region),
                        () -> "crossesSeam(" + region + ") " + in(fold));
            }
        }
    }

    @Test
    void aRegionOnNeitherSeamComesBackAsTheSameInstance() {
        BoundingBox region = new BoundingBox(0, 0, 0, 4, 4, 4);
        for (PeriodicFold fold : FOLDS) {
            assertSame(region, SeamSpans.foldAcrossSeam(fold, region), () -> in(fold));
        }
    }

    @Test
    void foldingKeepsYFoldsOnlySpanningAxesAndCoversTheComplement() {
        Random random = new Random(SEED);
        for (PeriodicFold fold : FOLDS) {
            for (int i = 0; i < SAMPLES; i++) {
                BoundingBox region = sampleWrappedCornerRegion(random, fold);
                BoundingBox folded = SeamSpans.foldAcrossSeam(fold, region);

                assertEquals(region.minY(), folded.minY(), () -> in(fold));
                assertEquals(region.maxY(), folded.maxY(), () -> in(fold));
                checkFoldedAxis(random, xAxis(fold), region.minX(), region.maxX(),
                        folded.minX(), folded.maxX(), fold);
                checkFoldedAxis(random, zAxis(fold), region.minZ(), region.maxZ(),
                        folded.minZ(), folded.maxZ(), fold);
            }
        }
    }

    private static void checkFoldedAxis(Random random, Axis axis, int min, int max,
            int foldedMin, int foldedMax, WorldFold fold) {
        if (!axis.spansNaive(min, max)) {
            assertEquals(min, foldedMin, () -> "non-spanning axis moved its start " + in(fold));
            assertEquals(max, foldedMax, () -> "non-spanning axis moved its end " + in(fold));
            return;
        }

        assertEquals(axis.widthBlocks(), (foldedMax - foldedMin) + (max - min),
                () -> "folded [" + min + ", " + max + "] " + in(fold));
        assertFalse(axis.isOver(foldedMin),
                () -> "folded [" + min + ", " + max + "] starts outside the world " + in(fold));
        assertTrue(foldedMax >= foldedMin,
                () -> "folded [" + min + ", " + max + "] runs backwards " + in(fold));
        for (int p = 0; p < 8; p++) {
            int coord = axis.wrap(axis.sampleBlock(random));
            assertTrue(axis.containsOnLattice(min, max, coord) || axis.containsOnLattice(foldedMin, foldedMax, coord),
                    () -> coord + " is covered by neither reading of [" + min + ", " + max + "] " + in(fold));
        }
    }

    @Test
    void aSkewedRegionWithinHalfTheLatticeIsLeftAlone() {
        BoundingBox region = new BoundingBox(-200, 0, -200, 200, 4, 200);

        assertFalse(SeamSpans.isCrossingSeam(SKEWED, region));
        assertSame(region, SeamSpans.foldAcrossSeam(SKEWED, region));
    }

    @Test
    void aSkewedRegionAcrossTheZSeamReadsTheShortWayThroughTheLattice() {
        BoundingBox region = new BoundingBox(100, 0, -500, 300, 4, 500);

        assertTrue(SeamSpans.isCrossingSeam(SKEWED, region));
        assertEquals(new BoundingBox(180, 0, 500, 300, 4, 524), SeamSpans.foldAcrossSeam(SKEWED, region));
    }

    @Test
    void whereBothDiagonalsFoldTheShorterRegionIsTaken() {
        PeriodicFold longSkewed = PeriodicFolds.of(
                FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-256, 256, -96, 96), 200));
        BoundingBox region = new BoundingBox(-2032, 0, -1520, 2944, 0, 1520);

        assertTrue(SeamSpans.isCrossingSeam(longSkewed, region));
        assertEquals(new BoundingBox(2944, 0, -1552, 2960, 0, -1520), SeamSpans.foldAcrossSeam(longSkewed, region));
    }
}
