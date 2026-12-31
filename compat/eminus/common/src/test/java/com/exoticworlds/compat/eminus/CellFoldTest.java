package com.exoticworlds.compat.eminus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.eminus.cell.CellFrame;
import com.eminus.cell.CellKey;
import com.eminus.cell.DetailLevel;
import com.exoticworlds.compat.lod.AlignedPeriod;
import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

class CellFoldTest {
    private static final int SECTION = SectionPos.SECTION_SIZE;
    private static final int LAPS_AROUND = 2;
    private static final double EYE_OFFSET = 0.37;
    private static final double PLACE_OFFSET_X = 0.31;
    private static final double PLACE_OFFSET_Z = 0.53;
    private static final int TINY_CHUNKS = 32;
    private static final int NETHER_CHUNKS = 16;
    private static final int ODD_CHUNKS = 37;
    private static final int SKEWED_CHUNKS = 64;
    private static final int SKEW_CHUNKS = 5;
    private static final int BLOCK_Y = 64;
    private static final double BLOCK_CENTER = 0.5;
    private static final int FAR_LAPS = 3;
    private static final int OFF_GRID_CHUNKS = 1875;
    private static final int CHUNK_SAMPLES = 40;

    private static PeriodicFold torus(int widthChunks) {
        return PeriodicFold.require(
                WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidths(widthChunks, widthChunks))));
    }

    private static PeriodicFold skewed(int widthChunks, int skewChunks) {
        return PeriodicFold.require(WorldFolds.of(
                FlatShape.latticeTorus(WorldLoopBounds.ofWidths(widthChunks, widthChunks), skewChunks)));
    }

    private static PeriodicFold cylinder(int widthChunks) {
        AxisBounds.Looped looped = new AxisBounds.Looped(-widthChunks / 2, widthChunks - widthChunks / 2);
        return PeriodicFold.require(
                WorldFolds.of(ShapeFixtures.torus(new WorldLoopBounds(looped, AxisBounds.Unbounded.INSTANCE))));
    }

    static Stream<Arguments> shapes() {
        return Stream.of(
                Arguments.of("tiny torus", torus(TINY_CHUNKS)),
                Arguments.of("nether torus", torus(NETHER_CHUNKS)),
                Arguments.of("odd torus", torus(ODD_CHUNKS)),
                Arguments.of("skewed torus", skewed(SKEWED_CHUNKS, SKEW_CHUNKS)),
                Arguments.of("odd cylinder", cylinder(ODD_CHUNKS)));
    }

    private record Voxel(long storedKey, int x, int z) {
    }

    private static Voxel voxelOf(CellFold fold, int level, int blockX, int blockZ) {
        long key = CellKey.pack(level, CellFrame.cellX(blockX, level), 0, CellFrame.cellZ(blockZ, level));
        return new Voxel(fold.foldKey(key), CellFrame.voxelX(blockX, level), CellFrame.voxelZ(blockZ, level));
    }

    private static List<int[]> latticeMoves(PeriodicFold worldFold, int skewBlocks) {
        int widthX = worldFold.isLooped(Direction.Axis.X) ? worldFold.getWidthBlocks(Direction.Axis.X) : 0;
        int widthZ = worldFold.isLooped(Direction.Axis.Z) ? worldFold.getWidthBlocks(Direction.Axis.Z) : 0;
        List<int[]> moves = new ArrayList<>();
        for (int lapZ = -LAPS_AROUND; lapZ <= LAPS_AROUND; lapZ++) {
            for (int lapX = -LAPS_AROUND; lapX <= LAPS_AROUND; lapX++) {
                if ((widthX != 0 || lapX == 0) && (widthZ != 0 || lapZ == 0)) {
                    moves.add(new int[] {lapX * widthX + lapZ * skewBlocks, lapZ * widthZ});
                }
            }
        }

        return moves;
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void aSectionWrittenOnOneSideReadsAtEveryLapOnEveryLevel(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        int sectionX = worldFold.isLooped(Direction.Axis.X) ? worldFold.getMaxBlock(Direction.Axis.X) - SECTION : 0;
        int sectionZ = worldFold.isLooped(Direction.Axis.Z) ? worldFold.getMinBlock(Direction.Axis.Z) : 0;

        for (int level = DetailLevel.MIN; level <= DetailLevel.MAX; level++) {
            Set<Voxel> written = new HashSet<>();
            for (int copy = 0; copy < fold.copies(level); copy++) {
                for (int x = 0; x < SECTION; x++) {
                    for (int z = 0; z < SECTION; z++) {
                        written.add(voxelOf(fold, level, sectionX + fold.copyOffsetX(level, copy) + x,
                                sectionZ + fold.copyOffsetZ(level, copy) + z));
                    }
                }
            }

            for (int[] move : latticeMoves(worldFold, worldFold.getBlockLattice().getSkew())) {
                for (int x = 0; x < SECTION; x++) {
                    for (int z = 0; z < SECTION; z++) {
                        Voxel read = voxelOf(fold, level, sectionX + move[0] + x, sectionZ + move[1] + z);
                        assertTrue(written.contains(read), name + " level " + level + " move " + move[0] + ","
                                + move[1] + " reads an unwritten voxel");
                    }
                }
            }

            AlignedPeriod period = AlignedPeriod.of(worldFold, worldFold.getBlockLattice().getSkew(),
                    Integer.numberOfTrailingZeros(DetailLevel.blocksPerCell(level)));
            for (Voxel voxel : written) {
                assertInsideAlignedWindow(worldFold, period, voxel.storedKey(), name);
            }
        }
    }

    private static void assertInsideAlignedWindow(PeriodicFold worldFold, AlignedPeriod period, long storedKey,
            String name) {
        if (worldFold.isLooped(Direction.Axis.X)) {
            long x = CellFrame.originXOf(storedKey);
            int min = worldFold.getMinBlock(Direction.Axis.X);
            assertTrue(x >= min && x < min + period.xBlocks(), name + " stores X " + x + " outside its window");
        }

        if (worldFold.isLooped(Direction.Axis.Z)) {
            long z = CellFrame.originZOf(storedKey);
            int min = worldFold.getMinBlock(Direction.Axis.Z);
            assertTrue(z >= min && z < min + period.zBlocks(), name + " stores Z " + z + " outside its window");
        }
    }

    @Test
    void aLapOffTheCellGridWritesEveryLapCopyInsideTheWindow() {
        CellFold fold = CellFold.of(torus(ODD_CHUNKS));
        int top = Integer.numberOfTrailingZeros(DetailLevel.blocksPerCell(DetailLevel.MAX));
        long laps = AlignedPeriod.blocks(ODD_CHUNKS * SECTION, top) / (ODD_CHUNKS * SECTION);
        assertEquals(laps * laps, fold.copies(DetailLevel.MAX));
        assertEquals(1, CellFold.of(torus(TINY_CHUNKS)).copies(DetailLevel.MAX));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void theWindowHoldsOneCopyOfEveryPlaceAroundTheCamera(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        double eyeX = worldFold.isLooped(Direction.Axis.X) ? worldFold.getMaxBlock(Direction.Axis.X) - EYE_OFFSET : EYE_OFFSET;
        double eyeZ = worldFold.isLooped(Direction.Axis.Z) ? worldFold.getMinBlock(Direction.Axis.Z) + EYE_OFFSET : EYE_OFFSET;
        List<int[]> moves = latticeMoves(worldFold, worldFold.getBlockLattice().getSkew());

        for (int x = -SECTION * SECTION; x < SECTION * SECTION; x += SECTION + 1) {
            for (int z = -SECTION * SECTION; z < SECTION * SECTION; z += SECTION + 1) {
                int inside = 0;
                for (int[] move : moves) {
                    double placeX = eyeX + x + PLACE_OFFSET_X + move[0];
                    double placeZ = eyeZ + z + PLACE_OFFSET_Z + move[1];
                    if (fold.isMeetingLap(placeX, placeZ, placeX, placeZ, eyeX, eyeZ, 0.0)) {
                        inside++;
                    }
                }

                assertEquals(1, inside, name + " holds " + inside + " copies of offset " + x + "," + z);
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void twoListedNodesShareAStoredKeyOnlyWhenBothCrossTheEdge(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        int skew = worldFold.getBlockLattice().getSkew();
        double eyeX = worldFold.isLooped(Direction.Axis.X) ? worldFold.getMaxBlock(Direction.Axis.X) - EYE_OFFSET : EYE_OFFSET;
        double eyeZ = worldFold.isLooped(Direction.Axis.Z) ? worldFold.getMinBlock(Direction.Axis.Z) + EYE_OFFSET : EYE_OFFSET;

        for (int level = DetailLevel.MIN; level <= DetailLevel.MAX; level++) {
            int sideBlocks = DetailLevel.blocksPerCell(level);
            int reach = farReachBlocks(worldFold) / sideBlocks + 2;
            int centerX = CellFrame.cellX((int) Math.floor(eyeX), level);
            int centerZ = CellFrame.cellZ((int) Math.floor(eyeZ), level);
            Map<Long, List<double[]>> byStoredKey = new HashMap<>();
            for (int cellX = centerX - reach; cellX <= centerX + reach; cellX++) {
                for (int cellZ = centerZ - reach; cellZ <= centerZ + reach; cellZ++) {
                    double minX = (double) cellX * sideBlocks;
                    double minZ = (double) cellZ * sideBlocks;
                    if (fold.isMeetingLap(minX, minZ, minX + sideBlocks, minZ + sideBlocks, eyeX, eyeZ, 0.0)) {
                        long key = CellKey.pack(level, cellX, 0, cellZ);
                        byStoredKey.computeIfAbsent(fold.foldKey(key), stored -> new ArrayList<>())
                                .add(new double[] {minX, minZ});
                    }
                }
            }

            assertFalse(byStoredKey.isEmpty(), name + " lists no node on level " + level);
            for (List<double[]> nodes : byStoredKey.values()) {
                if (nodes.size() < 2) {
                    continue;
                }

                for (double[] node : nodes) {
                    assertFalse(whollyInside(worldFold, skew, node[0], node[1], sideBlocks, eyeX, eyeZ),
                            name + " level " + level + " lists a node wholly inside beside its own copy");
                }
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void everyLapCopyOfABlockFoldsToOneStoredBlock(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        List<int[]> moves = latticeMoves(worldFold, worldFold.getBlockLattice().getSkew());

        for (int x = -SECTION * SECTION; x < SECTION * SECTION; x += SECTION + 1) {
            for (int z = -SECTION * SECTION; z < SECTION * SECTION; z += SECTION + 1) {
                long stored = fold.foldBlock(BlockPos.asLong(x, BLOCK_Y, z));
                assertEquals(stored, fold.foldBlock(stored), name + " folds a stored block again");
                for (int[] move : moves) {
                    assertEquals(stored, fold.foldBlock(BlockPos.asLong(x + move[0], BLOCK_Y, z + move[1])),
                            name + " stores the copy of " + x + "," + z + " moved by " + move[0] + "," + move[1]);
                }
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void theCopyNearTheEyeIsTheOneCopyTheLapHolds(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        double eyeX = worldFold.isLooped(Direction.Axis.X) ? worldFold.getMaxBlock(Direction.Axis.X) - EYE_OFFSET : EYE_OFFSET;
        double eyeZ = worldFold.isLooped(Direction.Axis.Z) ? worldFold.getMinBlock(Direction.Axis.Z) + EYE_OFFSET : EYE_OFFSET;
        List<int[]> moves = latticeMoves(worldFold, worldFold.getBlockLattice().getSkew());

        for (int x = -SECTION * SECTION; x < SECTION * SECTION; x += SECTION + 1) {
            for (int z = -SECTION * SECTION; z < SECTION * SECTION; z += SECTION + 1) {
                int blockX = (int) Math.floor(eyeX) + x;
                int blockZ = (int) Math.floor(eyeZ) + z;
                long copy = fold.copyNear(fold.foldBlock(BlockPos.asLong(blockX, BLOCK_Y, blockZ)), eyeX, eyeZ);
                double centerX = BlockPos.getX(copy) + BLOCK_CENTER;
                double centerZ = BlockPos.getZ(copy) + BLOCK_CENTER;
                assertTrue(fold.isMeetingLap(centerX, centerZ, centerX, centerZ, eyeX, eyeZ, 0.0),
                        name + " puts the copy of " + x + "," + z + " outside the lap");
                for (int[] move : moves) {
                    assertEquals(copy, fold.copyNear(BlockPos.asLong(blockX + move[0], BLOCK_Y, blockZ + move[1]),
                            eyeX, eyeZ), name + " picks another copy of " + x + "," + z);
                }
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapes")
    void aChunkReadsEveryBlockBackFromTheFoldedChunks(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        int chunkX = worldFold.isLooped(Direction.Axis.X)
                ? SectionPos.blockToSectionCoord(worldFold.getMaxBlock(Direction.Axis.X)) + FAR_LAPS * TINY_CHUNKS
                : 0;
        int chunkZ = worldFold.isLooped(Direction.Axis.Z)
                ? SectionPos.blockToSectionCoord(worldFold.getMinBlock(Direction.Axis.Z)) - FAR_LAPS * TINY_CHUNKS
                : 0;
        Set<Long> folded = new HashSet<>();
        for (long chunk : fold.foldedChunks(chunkX, chunkZ)) {
            folded.add(chunk);
        }

        double centerX = SectionPos.sectionToBlockCoord(chunkX, SectionPos.SECTION_HALF_SIZE);
        double centerZ = SectionPos.sectionToBlockCoord(chunkZ, SectionPos.SECTION_HALF_SIZE);
        for (int dx = 0; dx < SECTION; dx++) {
            for (int dz = 0; dz < SECTION; dz++) {
                long block = BlockPos.asLong(SectionPos.sectionToBlockCoord(chunkX) + dx, BLOCK_Y,
                        SectionPos.sectionToBlockCoord(chunkZ) + dz);
                long stored = fold.foldBlock(block);
                assertTrue(folded.contains(ChunkPositions.pack(SectionPos.blockToSectionCoord(BlockPos.getX(stored)),
                        SectionPos.blockToSectionCoord(BlockPos.getZ(stored)))), name + " misses a folded chunk");
                assertEquals(block, fold.copyNear(stored, centerX, centerZ), name + " reads a block back elsewhere");
            }
        }
    }

    static Stream<Arguments> shapesAndAnOffGridTorus() {
        return Stream.concat(shapes(), Stream.of(Arguments.of("off-grid torus", torus(OFF_GRID_CHUNKS))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("shapesAndAnOffGridTorus")
    void theChunkCopyNearTheCenterIsTheSameStoredChunkWithinTheLap(String name, PeriodicFold worldFold) {
        CellFold fold = CellFold.of(worldFold);
        int centerX = worldFold.isLooped(Direction.Axis.X) ? SectionPos.blockToSectionCoord(worldFold.getMaxBlock(Direction.Axis.X)) : 0;
        int centerZ = worldFold.isLooped(Direction.Axis.Z) ? SectionPos.blockToSectionCoord(worldFold.getMinBlock(Direction.Axis.Z)) : 0;
        int reach = SectionPos.blockToSectionCoord(farReachBlocks(worldFold));
        int step = Math.max(1, reach / CHUNK_SAMPLES);
        double eyeX = SectionPos.sectionToBlockCoord(centerX, SectionPos.SECTION_HALF_SIZE);
        double eyeZ = SectionPos.sectionToBlockCoord(centerZ, SectionPos.SECTION_HALF_SIZE);

        for (int chunkX = centerX - reach; chunkX <= centerX + reach; chunkX += step) {
            for (int chunkZ = centerZ - reach; chunkZ <= centerZ + reach; chunkZ += step) {
                long copy = fold.copyNearChunk(chunkX, chunkZ, centerX, centerZ);
                int copyX = ChunkPos.getX(copy);
                int copyZ = ChunkPos.getZ(copy);
                assertEquals(fold.foldChunkX(chunkX, chunkZ), fold.foldChunkX(copyX, copyZ),
                        name + " moves " + chunkX + "," + chunkZ + " onto another stored chunk");
                assertEquals(fold.foldChunkZ(chunkZ), fold.foldChunkZ(copyZ),
                        name + " moves " + chunkX + "," + chunkZ + " onto another stored chunk");
                double middleX = SectionPos.sectionToBlockCoord(copyX, SectionPos.SECTION_HALF_SIZE);
                double middleZ = SectionPos.sectionToBlockCoord(copyZ, SectionPos.SECTION_HALF_SIZE);
                assertTrue(fold.isMeetingLap(middleX, middleZ, middleX, middleZ, eyeX, eyeZ, BLOCK_CENTER),
                        name + " puts the copy of " + chunkX + "," + chunkZ + " outside the lap");
                assertEquals(copy, fold.copyNearChunk(copyX, copyZ, centerX, centerZ),
                        name + " moves the near copy of " + chunkX + "," + chunkZ + " again");
            }
        }
    }

    @Test
    void anUnshapedWorldFoldsNothing() {
        long key = CellKey.pack(DetailLevel.MAX, 12345, 3, -6789);
        assertEquals(key, CellFold.NONE.foldKey(key));
        assertEquals(1, CellFold.NONE.copies(DetailLevel.MIN));
        assertEquals(7, CellFold.NONE.foldChunkX(7, 9));
        long block = BlockPos.asLong(12345, BLOCK_Y, -6789);
        assertEquals(block, CellFold.NONE.foldBlock(block));
        assertEquals(block, CellFold.NONE.copyNear(block, 0.0, 0.0));
        assertEquals(ChunkPositions.pack(7, 9), CellFold.NONE.copyNearChunk(7, 9, 1000, -1000));
        assertEquals(1, CellFold.NONE.foldedChunks(7, 9).length);
        assertTrue(CellFold.NONE.isMeetingLap(1.0e6, 1.0e6, 1.0e6, 1.0e6, 0.0, 0.0, 0.0));
        assertFalse(CellFold.of(null).isRepeating());
        assertNotEquals(CellFold.NONE, CellFold.of(torus(TINY_CHUNKS)));
        assertEquals(CellFold.of(torus(TINY_CHUNKS)), CellFold.of(torus(TINY_CHUNKS)));
    }

    @Test
    void aCuboidFoldsNothing() {
        assertSame(CellFold.NONE, CellFold.of(MapFolds.cuboid(2, 3, 2)));
    }

    private static int farReachBlocks(PeriodicFold worldFold) {
        int widest = 0;
        for (Direction.Axis axis : List.of(Direction.Axis.X, Direction.Axis.Z)) {
            if (worldFold.isLooped(axis)) {
                widest = Math.max(widest, worldFold.getWidthBlocks(axis));
            }
        }

        return widest * LAPS_AROUND;
    }

    private static boolean whollyInside(PeriodicFold worldFold, int skew, double minX, double minZ, int sideBlocks, double eyeX,
            double eyeZ) {
        for (double cornerX : new double[] {minX, minX + sideBlocks}) {
            for (double cornerZ : new double[] {minZ, minZ + sideBlocks}) {
                double dz = cornerZ - eyeZ;
                double dx = cornerX - eyeX;
                if (worldFold.isLooped(Direction.Axis.Z)) {
                    double widthZ = worldFold.getWidthBlocks(Direction.Axis.Z);
                    if (Math.abs(dz) >= widthZ / 2) {
                        return false;
                    }

                    dx -= dz / widthZ * skew;
                }

                if (worldFold.isLooped(Direction.Axis.X) && Math.abs(dx) >= worldFold.getWidthBlocks(Direction.Axis.X) / 2.0) {
                    return false;
                }
            }
        }

        return true;
    }
}
