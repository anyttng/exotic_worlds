package com.exoticworlds.shape.flat.fold;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.core.fold.transform.SeamTransform;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.fold.SeamSpans;
import com.exoticworlds.shape.flat.seam.LatticeArrivalMapper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.EVEN;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.PER_AXIS;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.SQUARE;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.X_ONLY_BOUNDS;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

class IdentityFastPathTest {
    private static final long SEED = 0x1DEA5L;
    private static final int SAMPLES = 600;
    private static final int CHUNK_BLOCKS = 16;
    private static final int REACH_CAP_BLOCKS = 16_000;
    private static final int REACH_CAP_CHUNKS = 1_000;
    private static final int UNBOUNDED_REGION_REACH_BLOCKS = 64;
    private static final int WORLD_FLOOR = -64;
    private static final int WORLD_HEIGHT_BLOCKS = 384;
    private static final int SECTION_FLOOR = -4;
    private static final int SECTION_COUNT = 24;
    private static final int SKEW_CHUNKS = 5;
    private static final int MIRROR_LINE_CHUNK = 5;
    private static final double NETHER_SCALE = 0.125;
    private static final double SHIFT_TOLERANCE = 1.0e-9;
    private static final int COPY_REACH_LAPS = 3;
    private static final int WIDE_REGION_LAPS = 3;

    private static final List<PeriodicFold> DECK_GROUP = List.of(
            new DeckGroupFold(ShapeFixtures.torus(SQUARE), ShapeOptions.DEFAULT),
            new DeckGroupFold(FlatShape.latticeTorus(SQUARE, SKEW_CHUNKS), ShapeOptions.DEFAULT),
            new DeckGroupFold(ShapeFixtures.mirrored(X_ONLY_BOUNDS, Direction.Axis.Z, 0), ShapeOptions.DEFAULT),
            new DeckGroupFold(ShapeFixtures.mirrored(SQUARE, Direction.Axis.Z, MIRROR_LINE_CHUNK),
                    ShapeOptions.DEFAULT));

    private static final List<PeriodicFold> UNCOUPLED = PER_AXIS.stream().map(PeriodicFold::require).toList();

    private static final List<PeriodicFold> FOLDS = Stream.concat(UNCOUPLED.stream(), DECK_GROUP.stream()).toList();

    private static final List<PeriodicFold> DECOMPOSABLE = FOLDS.stream()
            .filter(PeriodicFold::isDecomposedPerAxis).toList();

    @Test
    void blockFoldKeepsItsValueAndReturnsAnInBoundsArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos pos = sampleBlockPos(random, fold);
            BlockPos folded = fold.fold(pos);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new BlockPos(blockX(fold).fold(pos.getX()), pos.getY(), blockZ(fold).fold(pos.getZ())),
                        folded, () -> "fold(" + pos + ") " + in(fold));
            }

            assertUntouched(pos, folded, !fold.isOver(pos), fold);
        });
    }

    @Test
    void blockNearestCopyOfAnInsidePositionKeepsItsValueAndReturnsAnUnshiftedArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos anchor = sampleBlockPos(random, fold);
            BlockPos inside = insideBlockPos(random, fold);
            BlockPos nearest = fold.nearestCopy(anchor, inside);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new BlockPos(
                        blockX(fold).nearestCopy(anchor.getX(), inside.getX()), inside.getY(),
                        blockZ(fold).nearestCopy(anchor.getZ(), inside.getZ())),
                        nearest, () -> "nearestCopy(" + anchor + ", " + inside + ") " + in(fold));
            }

            assertUntouched(inside, nearest, fold);
        });
    }

    @Test
    void chunkFoldKeepsItsValueAndReturnsAnInBoundsArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            ChunkPos pos = sampleChunkPos(random, fold);
            ChunkPos folded = fold.fold(pos);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new ChunkPos(
                        chunkX(fold).fold(ChunkPositions.getX(pos)), chunkZ(fold).fold(ChunkPositions.getZ(pos))),
                                folded,
                        () -> "fold(" + pos + ") " + in(fold));
            }

            assertUntouched(pos, folded, !fold.isOver(pos), fold);
        });
    }

    @Test
    void chunkNearestCopyOfAnInsideChunkKeepsItsValueAndReturnsAnUnshiftedArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            ChunkPos anchor = sampleChunkPos(random, fold);
            ChunkPos inside = insideChunkPos(random, fold);
            ChunkPos nearest = fold.nearestCopy(anchor, inside);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new ChunkPos(
                        chunkX(fold).nearestCopy(ChunkPositions.getX(anchor), ChunkPositions.getX(inside)),
                        chunkZ(fold).nearestCopy(ChunkPositions.getZ(anchor), ChunkPositions.getZ(inside))),
                        nearest, () -> "nearestCopy(" + anchor + ", " + inside + ") " + in(fold));
            }

            assertUntouched(inside, nearest, fold);
        });
    }

    @Test
    void sectionFoldKeepsItsValueAndReturnsAnInBoundsArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            SectionPos pos = sampleSectionPos(random, fold);
            SectionPos folded = fold.fold(pos);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(SectionPos.of(chunkX(fold).fold(pos.x()), pos.y(), chunkZ(fold).fold(pos.z())), folded,
                        () -> "fold(" + pos + ") " + in(fold));
            }

            assertUntouched(pos, folded, !fold.isOver(pos.chunk()), fold);
        });
    }

    @Test
    void theFoldTransformationSeatsThePositionAndStandsDownInsideTheBounds() {
        forEach(FOLDS, (fold, random) -> {
            Vec3 vec = sampleVec(random, fold);
            DeckTransformation lap = fold.foldTransformation(vec);

            assertEquals(fold.fold(vec), lap.apply(vec),
                    () -> "foldTransformation(" + vec + ").apply is not fold(" + vec + ") " + in(fold));

            if (!fold.isOver(vec)) {
                assertSame(DeckTransformation.IDENTITY, lap,
                        () -> "foldTransformation(" + vec + ") allocated an identity " + in(fold));
                assertSame(vec, lap.apply(vec),
                        () -> "foldTransformation(" + vec + ").apply rebuilt its argument " + in(fold));
            }
        });
    }

    @Test
    void theNearestCopyTransformationSeatsTheTargetAndStandsDownOnTheCopyItAlreadyIs() {
        forEach(FOLDS, (fold, random) -> {
            Vec3 anchor = sampleVec(random, fold);
            Vec3 vec = sampleVec(random, fold);
            Vec3 nearest = fold.nearestCopy(anchor, vec);
            DeckTransformation move = fold.nearestCopyTransformation(anchor, vec);

            assertEquals(nearest, move.apply(vec),
                    () -> "nearestCopyTransformation(" + anchor + ", " + vec + ").apply is not nearestCopy "
                            + in(fold));

            if (nearest.equals(vec)) {
                assertSame(DeckTransformation.IDENTITY, move,
                        () -> "nearestCopyTransformation(" + anchor + ", " + vec + ") allocated an identity "
                                + in(fold));
                assertSame(vec, move.apply(vec),
                        () -> "nearestCopyTransformation(" + anchor + ", " + vec + ").apply rebuilt its argument "
                                + in(fold));
            }
        });
    }

    @Test
    void theBlockNearestCopyTransformationSeatsTheTargetAndStandsDownOnTheCopyItAlreadyIs() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos anchor = sampleBlockPos(random, fold);
            BlockPos pos = sampleBlockPos(random, fold);
            BlockPos nearest = fold.nearestCopy(anchor, pos);
            DeckTransformation move = fold.nearestCopyTransformation(anchor, pos);

            assertEquals(nearest, move.apply(pos),
                    () -> "nearestCopyTransformation(" + anchor + ", " + pos + ").apply is not nearestCopy "
                            + in(fold));

            if (nearest.equals(pos)) {
                assertSame(DeckTransformation.IDENTITY, move,
                        () -> "nearestCopyTransformation(" + anchor + ", " + pos + ") allocated an identity "
                                + in(fold));
                assertSame(pos, move.apply(pos),
                        () -> "nearestCopyTransformation(" + anchor + ", " + pos + ").apply rebuilt its argument "
                                + in(fold));
            }
        });
    }

    @Test
    void vectorFoldKeepsItsValueAndReturnsAnInBoundsArgumentUntouched() {
        forEach(FOLDS, (fold, random) -> {
            Vec3 vec = sampleVec(random, fold);
            Vec3 folded = fold.fold(vec);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new Vec3(blockX(fold).fold(vec.x), vec.y, blockZ(fold).fold(vec.z)), folded,
                        () -> "fold(" + vec + ") " + in(fold));
            }

            assertUntouched(vec, folded, !fold.isOver(vec), fold);
        });
    }

    @Test
    void vectorNearestCopyKeepsItsValueAndReturnsAnUnshiftedTargetUntouched() {
        forEach(FOLDS, (fold, random) -> {
            Vec3 ref = sampleVec(random, fold);
            Vec3 target = sampleVec(random, fold);
            Vec3 nearest = fold.nearestCopy(ref, target);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new Vec3(
                        nearestCopy(blockX(fold), ref.x, target.x), target.y, nearestCopy(blockZ(fold), ref.z, target.z)),
                        nearest, () -> "nearestCopy(" + ref + ", " + target + ") " + in(fold));
            }

            assertUntouched(target, nearest, fold);
        });
    }

    @Test
    void blockNearestCopyKeepsItsValueAndReturnsAnUnshiftedTargetUntouched() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos ref = sampleBlockPos(random, fold);
            BlockPos target = sampleBlockPos(random, fold);
            BlockPos nearest = fold.nearestCopy(ref, target);

            if (fold.isDecomposedPerAxis()) {
                assertEquals(new BlockPos(
                        nearestCopy(blockX(fold), ref.getX(), target.getX()), target.getY(),
                        nearestCopy(blockZ(fold), ref.getZ(), target.getZ())),
                        nearest, () -> "nearestCopy(" + ref + ", " + target + ") " + in(fold));
            }

            assertUntouched(target, nearest, fold);
        });
    }

    @Test
    void theOrientedFoldsCarryTheSameValueAndTheSameInstanceAsThePlainOnes() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos block = sampleBlockPos(random, fold);
            Vec3 vec = sampleVec(random, fold);
            ChunkPos chunk = sampleChunkPos(random, fold);
            BlockPos orientedBlock = fold.foldOriented(block).value();
            Vec3 orientedVec = fold.foldOriented(vec).value();
            ChunkPos orientedChunk = fold.foldOriented(chunk).value();

            assertEquals(fold.fold(block), orientedBlock, () -> "foldOriented(" + block + ") " + in(fold));
            assertEquals(fold.fold(vec), orientedVec, () -> "foldOriented(" + vec + ") " + in(fold));
            assertEquals(fold.fold(chunk), orientedChunk, () -> "foldOriented(" + chunk + ") " + in(fold));
            assertUntouched(block, orientedBlock, !fold.isOver(block), fold);
            assertUntouched(vec, orientedVec, !fold.isOver(vec), fold);
            assertUntouched(chunk, orientedChunk, !fold.isOver(chunk), fold);
        });
    }

    @Test
    void theOrientedNearestCopiesCarryTheSameValueAndTheSameInstanceAsThePlainOnes() {
        forEach(FOLDS, (fold, random) -> {
            BlockPos blockRef = sampleBlockPos(random, fold);
            BlockPos block = sampleBlockPos(random, fold);
            Vec3 vecRef = sampleVec(random, fold);
            Vec3 vec = sampleVec(random, fold);
            BlockPos orientedBlock = fold.nearestCopyOriented(blockRef, block).value();
            Vec3 orientedVec = fold.nearestCopyOriented(vecRef, vec).value();

            assertEquals(fold.nearestCopy(blockRef, block), orientedBlock,
                    () -> "nearestCopyOriented(" + blockRef + ", " + block + ") " + in(fold));
            assertEquals(fold.nearestCopy(vecRef, vec), orientedVec,
                    () -> "nearestCopyOriented(" + vecRef + ", " + vec + ") " + in(fold));
            assertUntouched(block, orientedBlock, fold);
            assertUntouched(vec, orientedVec, fold);
        });
    }

    @Test
    void theDeckTransformationOfAChunkOntoItselfIsTheIdentityInstance() {
        forEach(FOLDS, (fold, random) -> {
            ChunkPos chunk = sampleChunkPos(random, fold);
            BoundingBox box = new BoundingBox(chunk.getMinBlockX(), 0, chunk.getMinBlockZ(),
                    chunk.getMaxBlockX(), 10, chunk.getMaxBlockZ());

            assertSame(DeckTransformation.IDENTITY, PeriodicFold.of(fold).deckTransformation(chunk, chunk),
                    () -> "a chunk carried onto itself " + in(fold));
            assertSame(box, DeckTransformation.IDENTITY.apply(box), "the identity rebuilt a box");
            assertSame(chunk, DeckTransformation.IDENTITY.apply(chunk), "the identity rebuilt a chunk");
        });
    }

    @Test
    void crossesBoundsAgreesWithWhetherTheSplitChangesAnything() {
        forEach(FOLDS, (fold, random) -> {
            AABB box = sampleBox(random, fold);
            List<WorldFold.Folded<AABB>> pieces = fold.split(box);
            boolean untouched = pieces.size() == 1 && pieces.getFirst().value() == box;

            assertEquals(untouched, !fold.isCrossingBounds(box), () -> "crossesBounds(" + box + ") " + in(fold));
        });
    }

    @Test
    void aRegionInsideTheBoundsSplitsIntoItself() {
        forEach(FOLDS, (fold, random) -> {
            BoundingBox region = sampleRegion(random, fold);
            List<WorldFold.Folded<BoundingBox>> pieces = fold.split(region);
            boolean untouched = pieces.size() == 1 && pieces.getFirst().value() == region;

            assertEquals(untouched, !fold.isCrossingBounds(region), () -> "crossesBounds(" + region + ") " + in(fold));
        });
    }

    @Test
    void nearestCopyOrientedBoxKeepsItsValueAndReturnsABoxWhoseCenterNeedsNoShiftUntouched() {
        forEach(FOLDS, (fold, random) -> {
            AABB box = sampleBox(random, fold);
            boolean anchoredAtTheCenter = random.nextBoolean();
            Vec3 ref = anchoredAtTheCenter ? box.getCenter() : sampleVec(random, fold);
            AABB folded = fold.nearestCopyOriented(ref, box).value();

            if (fold.isDecomposedPerAxis()) {
                double centerX = (box.minX + box.maxX) / 2.0;
                double centerZ = (box.minZ + box.maxZ) / 2.0;
                double shiftX = nearestCopy(blockX(fold), ref.x, centerX) - centerX;
                double shiftZ = nearestCopy(blockZ(fold), ref.z, centerZ) - centerZ;
                assertBoxEquals(box.move(shiftX, 0.0, shiftZ), folded,
                        () -> "nearestCopyOriented(" + ref + ", " + box + ") " + in(fold));
            }

            assertUntouched(box, folded, anchoredAtTheCenter, fold);
        });
    }

    @Test
    void foldAcrossSeamReturnsARegionSpanningNoSeamUntouched() {
        forEach(UNCOUPLED, (fold, random) -> {
            BoundingBox region = sampleRegion(random, fold);
            BoundingBox folded = SeamSpans.foldAcrossSeam(fold, region);

            assertUntouched(region, folded, !SeamSpans.isCrossingSeam(fold, region), fold);
        });
    }

    @Test
    void arrivalMappingReturnsAPositionThatMapsOntoItselfUntouched() {
        forEach(UNCOUPLED, (fold, random) -> {
            Vec3 inside = insideVec(random, fold);
            PeriodicFold destination = UNCOUPLED.get(random.nextInt(UNCOUPLED.size()));
            Vec3 position = sampleVec(random, fold);
            double declaredScale = random.nextBoolean() ? 1.0 : NETHER_SCALE;

            assertSame(inside, new LatticeArrivalMapper(fold).map(fold, inside, 1.0),
                    () -> "a position mapped onto its own world " + in(fold));
            assertUntouched(position, new LatticeArrivalMapper(destination).map(fold, position, declaredScale), fold);
        });
    }

    @Test
    void copiesTouchingIsTheLapProductWhereTheShapeDecomposes() {
        forEach(DECOMPOSABLE, (fold, random) -> {
            BoundingBox region = wideRegion(random, fold);
            int reach = random.nextInt(COPY_REACH_LAPS + 1);
            List<DeckTransformation> copies = fold.copiesTouching(region, reach);

            Set<DeckTransformation> expected = new HashSet<>();
            for (int lapX : laps(blockX(fold), region.minX(), region.maxX(), reach)) {
                for (int lapZ : laps(blockZ(fold), region.minZ(), region.maxZ(), reach)) {
                    expected.add(new DeckTransformation(SeamTransform.translation(
                            lapX * blockX(fold).domainLength, lapZ * blockZ(fold).domainLength)));
                }
            }

            assertEquals(expected, new HashSet<>(copies),
                    () -> "copiesTouching(" + region + ", " + reach + ") " + in(fold));
            assertEquals(expected.size(), copies.size(), () -> "a copy listed twice " + in(fold));
            for (int index = 0; index < copies.size(); index++) {
                if (copies.get(index).isIdentity()) {
                    assertEquals(0, index, () -> "the identity is not first in " + copies + " " + in(fold));
                    assertSame(DeckTransformation.IDENTITY, copies.get(index), () -> in(fold));
                }
            }
        });
    }

    @Test
    void foldsOntoItselfIsWiderThanTheWorldOnEitherAxisWhereTheShapeDecomposes() {
        forEach(DECOMPOSABLE, (fold, random) -> {
            BoundingBox region = wideRegion(random, fold);
            boolean expected = widerThanTheWorld(blockX(fold), region.getXSpan())
                    || widerThanTheWorld(blockZ(fold), region.getZSpan());

            assertEquals(expected, fold.isFoldedOntoItself(region), () -> "foldsOntoItself(" + region + ") " + in(fold));
        });
    }

    @Test
    void aRegionInsideTheBoundsListsTheIdentityInstanceAloneAndNeverFoldsOntoItself() {
        forEach(FOLDS, (fold, random) -> {
            BoundingBox region = insideRegion(random, fold);
            List<DeckTransformation> copies = fold.copiesTouching(region, random.nextInt(COPY_REACH_LAPS + 1));

            assertEquals(1, copies.size(), () -> "copiesTouching(" + region + ") " + in(fold));
            assertSame(DeckTransformation.IDENTITY, copies.getFirst(), () -> in(fold));
            assertFalse(fold.isFoldedOntoItself(region), () -> "foldsOntoItself(" + region + ") " + in(fold));
        });
    }

    @Test
    void aNegativeReachIsRefused() {
        forEach(FOLDS, (fold, random) -> {
            BoundingBox region = sampleRegion(random, fold);
            assertThrows(IllegalArgumentException.class, () -> fold.copiesTouching(region, -1), () -> in(fold));
        });
    }

    @Test
    void aBoxWhoseFarEdgeRestsOnTheUpperBoundCrossesNothing() {
        AABB box = new AABB(500.0, 60.0, 500.0, 512.0, 62.0, 512.0);

        assertSame(box, EVEN.split(box).getFirst().value());
    }

    @Test
    void aBoxAndARegionInsideTheBoundsAreOneUnturnedPiece() {
        AABB box = new AABB(-20.0, 60.0, 30.0, -4.0, 62.0, 46.0);
        BoundingBox region = new BoundingBox(-20, 60, 30, -4, 62, 46);

        assertUncut(box, EVEN.split(box));
        assertUncut(region, EVEN.split(region));
    }

    private static <T> void assertUncut(T whole, List<WorldFold.Folded<T>> pieces) {
        assertEquals(1, pieces.size());
        assertSame(whole, pieces.getFirst().value());
        assertEquals(FoldOrientation.IDENTITY, pieces.getFirst().orientation());
    }

    @Test
    void aBoxOfNoWidthOnTheUpperBoundStillFolds() {
        AABB box = new AABB(512.0, 60.0, 512.0, 512.0, 60.0, 512.0);
        AABB folded = EVEN.split(box).getFirst().value();

        assertNotSame(box, folded);
        assertEquals(-512.0, folded.minX);
        assertEquals(-512.0, folded.minZ);
    }

    @Test
    void aBoxRunningPastTheBoundsIsStillCutApart() {
        AABB box = new AABB(500.0, 60.0, -100.0, 520.0, 62.0, -90.0);

        assertEquals(2, EVEN.split(box).size());
    }

    private static void assertBoxEquals(AABB expected, AABB actual, Supplier<String> message) {
        assertEquals(expected.minX, actual.minX, SHIFT_TOLERANCE, message);
        assertEquals(expected.minY, actual.minY, SHIFT_TOLERANCE, message);
        assertEquals(expected.minZ, actual.minZ, SHIFT_TOLERANCE, message);
        assertEquals(expected.maxX, actual.maxX, SHIFT_TOLERANCE, message);
        assertEquals(expected.maxY, actual.maxY, SHIFT_TOLERANCE, message);
        assertEquals(expected.maxZ, actual.maxZ, SHIFT_TOLERANCE, message);
    }

    private static <T> void assertUntouched(T argument, T result, PeriodicFold fold) {
        assertUntouched(argument, result, false, fold);
    }

    private static <T> void assertUntouched(T argument, T result, boolean mustBeUnmoved, PeriodicFold fold) {
        if (mustBeUnmoved || result.equals(argument)) {
            assertSame(argument, result, () -> "an unmoved " + argument + " must come back as itself " + in(fold));
        }
    }

    private static double nearestCopy(WrapDomain domain, double ref, double coord) {
        if (domain instanceof WrapDomain.Noop) {
            return coord;
        }

        double nearest = coord;
        for (int laps = -8; laps <= 8; laps++) {
            double candidate = coord - laps * (double) domain.domainLength;
            double candidateGap = Math.abs(candidate - ref);
            double nearestGap = Math.abs(nearest - ref);
            if (candidateGap < nearestGap
                    || (candidateGap == nearestGap && Math.abs(candidate - coord) < Math.abs(nearest - coord))) {
                nearest = candidate;
            }
        }

        return nearest;
    }

    private static int nearestCopy(WrapDomain domain, int ref, int coord) {
        return (int) nearestCopy(domain, (double) ref, (double) coord);
    }

    private interface Case {
        void check(PeriodicFold fold, Random random);
    }

    private static void forEach(List<PeriodicFold> folds, Case body) {
        for (PeriodicFold fold : folds) {
            Random random = new Random(SEED);
            for (int sample = 0; sample < SAMPLES; sample++) {
                body.check(fold, random);
            }
        }
    }

    private static int sampleCoord(Random random, int width, int cap) {
        int span = width == 0 ? cap : Math.min(3 * width, cap);
        return random.nextInt(2 * span + 1) - span;
    }

    private static int widthBlocks(AxisBounds.Looped looped) {
        return looped.getWidthChunks() * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    private static int sampleBlockCoord(Random random, AxisBounds axis) {
        return sampleCoord(random, axis instanceof AxisBounds.Looped looped ? widthBlocks(looped) : 0,
                REACH_CAP_BLOCKS);
    }

    private static int sampleChunkCoord(Random random, AxisBounds axis) {
        return sampleCoord(random, axis instanceof AxisBounds.Looped looped ? looped.getWidthChunks() : 0,
                REACH_CAP_CHUNKS);
    }

    private static int insideBlockCoord(Random random, AxisBounds axis) {
        return axis instanceof AxisBounds.Looped looped
                ? looped.getMinBlock() + random.nextInt(widthBlocks(looped))
                : sampleBlockCoord(random, axis);
    }

    private static int insideChunkCoord(Random random, AxisBounds axis) {
        return axis instanceof AxisBounds.Looped looped
                ? looped.minChunk() + random.nextInt(looped.getWidthChunks())
                : sampleChunkCoord(random, axis);
    }

    private static int regionSpanBlocks(Random random, AxisBounds axis) {
        return random.nextInt(
                (axis instanceof AxisBounds.Looped looped ? widthBlocks(looped) : UNBOUNDED_REGION_REACH_BLOCKS) + 1);
    }

    private static int sampleY(Random random) {
        return WORLD_FLOOR + random.nextInt(WORLD_HEIGHT_BLOCKS);
    }

    private static BlockPos sampleBlockPos(Random random, PeriodicFold fold) {
        return new BlockPos(sampleBlockCoord(random, fold.getBounds().x()), sampleY(random),
                sampleBlockCoord(random, fold.getBounds().z()));
    }

    private static BlockPos insideBlockPos(Random random, PeriodicFold fold) {
        return new BlockPos(insideBlockCoord(random, fold.getBounds().x()), sampleY(random),
                insideBlockCoord(random, fold.getBounds().z()));
    }

    private static ChunkPos sampleChunkPos(Random random, PeriodicFold fold) {
        return new ChunkPos(sampleChunkCoord(random, fold.getBounds().x()), sampleChunkCoord(random, fold.getBounds().z()));
    }

    private static ChunkPos insideChunkPos(Random random, PeriodicFold fold) {
        return new ChunkPos(insideChunkCoord(random, fold.getBounds().x()), insideChunkCoord(random, fold.getBounds().z()));
    }

    private static SectionPos sampleSectionPos(Random random, PeriodicFold fold) {
        return SectionPos.of(sampleChunkCoord(random, fold.getBounds().x()),
                SECTION_FLOOR + random.nextInt(SECTION_COUNT), sampleChunkCoord(random, fold.getBounds().z()));
    }

    private static Vec3 sampleVec(Random random, PeriodicFold fold) {
        return new Vec3(sampleBlockCoord(random, fold.getBounds().x()) + random.nextDouble(),
                sampleY(random) + random.nextDouble(),
                sampleBlockCoord(random, fold.getBounds().z()) + random.nextDouble());
    }

    private static Vec3 insideVec(Random random, PeriodicFold fold) {
        return new Vec3(insideBlockCoord(random, fold.getBounds().x()) + random.nextDouble(),
                sampleY(random) + random.nextDouble(),
                insideBlockCoord(random, fold.getBounds().z()) + random.nextDouble());
    }

    private static AABB sampleBox(Random random, PeriodicFold fold) {
        double minX = sampleBlockCoord(random, fold.getBounds().x()) + random.nextDouble();
        double minZ = sampleBlockCoord(random, fold.getBounds().z()) + random.nextDouble();
        double minY = sampleY(random);
        return new AABB(minX, minY, minZ,
                minX + random.nextDouble() * 24.0, minY + random.nextDouble() * 4.0,
                minZ + random.nextDouble() * 24.0);
    }

    private static BoundingBox sampleRegion(Random random, PeriodicFold fold) {
        int minX = sampleBlockCoord(random, fold.getBounds().x());
        int minZ = sampleBlockCoord(random, fold.getBounds().z());
        int minY = sampleY(random);
        return new BoundingBox(minX, minY, minZ,
                minX + regionSpanBlocks(random, fold.getBounds().x()), minY + random.nextInt(CHUNK_BLOCKS),
                minZ + regionSpanBlocks(random, fold.getBounds().z()));
    }

    private static List<Integer> laps(WrapDomain domain, int min, int max, int reach) {
        if (domain instanceof WrapDomain.Noop) {
            return List.of(0);
        }

        int first = Math.max(Math.floorDiv(min - domain.lowerBound, domain.domainLength), -reach);
        int last = Math.min(Math.floorDiv(max - domain.lowerBound, domain.domainLength), reach);
        List<Integer> laps = new ArrayList<>();
        for (int lap = first; lap <= last; lap++) {
            laps.add(lap);
        }

        return laps;
    }

    private static boolean widerThanTheWorld(WrapDomain domain, int span) {
        return !(domain instanceof WrapDomain.Noop) && span > domain.domainLength;
    }

    private static int wideSpanBlocks(Random random, AxisBounds axis) {
        return random.nextInt((axis instanceof AxisBounds.Looped looped
                ? WIDE_REGION_LAPS * widthBlocks(looped)
                : UNBOUNDED_REGION_REACH_BLOCKS) + 1);
    }

    private static BoundingBox wideRegion(Random random, PeriodicFold fold) {
        int minX = sampleBlockCoord(random, fold.getBounds().x());
        int minZ = sampleBlockCoord(random, fold.getBounds().z());
        int minY = sampleY(random);
        return new BoundingBox(minX, minY, minZ,
                minX + wideSpanBlocks(random, fold.getBounds().x()), minY + random.nextInt(CHUNK_BLOCKS),
                minZ + wideSpanBlocks(random, fold.getBounds().z()));
    }

    private static int insideSpanBlocks(Random random, AxisBounds axis, int min) {
        return axis instanceof AxisBounds.Looped looped
                ? random.nextInt(looped.getMaxBlock() - min)
                : regionSpanBlocks(random, axis);
    }

    private static BoundingBox insideRegion(Random random, PeriodicFold fold) {
        int minX = insideBlockCoord(random, fold.getBounds().x());
        int minZ = insideBlockCoord(random, fold.getBounds().z());
        int minY = sampleY(random);
        return new BoundingBox(minX, minY, minZ,
                minX + insideSpanBlocks(random, fold.getBounds().x(), minX), minY + random.nextInt(CHUNK_BLOCKS),
                minZ + insideSpanBlocks(random, fold.getBounds().z(), minZ));
    }

    private static WrapDomain blockX(PeriodicFold fold) {
        return fold.getBlockLattice().getX();
    }

    private static WrapDomain blockZ(PeriodicFold fold) {
        return fold.getBlockLattice().getZ();
    }

    private static WrapDomain chunkX(PeriodicFold fold) {
        return fold.getChunkLattice().getX();
    }

    private static WrapDomain chunkZ(PeriodicFold fold) {
        return fold.getChunkLattice().getZ();
    }

    private static String in(PeriodicFold fold) {
        return "in " + fold;
    }
}
