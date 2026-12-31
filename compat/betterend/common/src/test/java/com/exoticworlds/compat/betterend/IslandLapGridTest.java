package com.exoticworlds.compat.betterend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.worldgen.LapFrame;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.BlockPos;

class IslandLapGridTest {
    private static final int LAP_BLOCKS = 4096;

    private static final int LAP_CHUNKS = LAP_BLOCKS / 16;

    private static final double DISTANCE_BLOCKS = 150.0;

    private static final int SKEW_CHUNKS = 96;

    private static final WrapDomain LAP_DOMAIN = new WrapDomain(-LAP_BLOCKS / 2, LAP_BLOCKS / 2);

    private static final IslandLapGrid GRID = new IslandLapGrid(IslandLapAxis.of(LAP_DOMAIN, DISTANCE_BLOCKS),
            IslandLapAxis.of(LAP_DOMAIN, DISTANCE_BLOCKS), new LapFrame(TranslationLattice.unskewed(LAP_DOMAIN, LAP_DOMAIN)));

    private static final TranslationLattice SKEWED_LATTICE = PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(
            ShapeFixtures.loopedBounds(-LAP_CHUNKS / 2, LAP_CHUNKS / 2, -LAP_CHUNKS / 2, LAP_CHUNKS / 2), SKEW_CHUNKS)))
            .getBlockLattice();

    private static final IslandLapGrid SKEWED = new IslandLapGrid(IslandLapAxis.of(SKEWED_LATTICE.getX(), DISTANCE_BLOCKS),
            IslandLapAxis.of(SKEWED_LATTICE.getZ(), DISTANCE_BLOCKS), new LapFrame(SKEWED_LATTICE));

    private static final int COPY_REACH_LAPS = 3;

    private static final int SAMPLES_PER_CELL = 4;

    private static final int CENTRAL_Y = 64;

    private static final BlockPos CENTRAL = new BlockPos(0, CENTRAL_Y, 0);

    @Test
    void aCellOneLatticeVectorAwaySeatsTheSameCanonicalIslandOneVectorOn() {
        for (IslandLapGrid grid : new IslandLapGrid[] {GRID, SKEWED}) {
            TranslationLattice lattice = grid == GRID ? TranslationLattice.unskewed(LAP_DOMAIN, LAP_DOMAIN) : SKEWED_LATTICE;
            for (int cellX = -2; cellX < grid.x().cells() + 2; cellX++) {
                for (int cellZ = -2; cellZ < grid.z().cells() + 2; cellZ += 3) {
                    BlockPos canonical = canonicalIn(grid, grid.x().wrap(cellX), grid.z().wrap(cellZ));
                    SeatedIslandPos here = grid.seat(canonical, cellX, cellZ);
                    String name = "cell " + cellX + ", " + cellZ;
                    assertSame(canonical, here.getCanonical(), name);
                    assertEquals(here.offset(lattice.getX().domainLength, 0, 0),
                            grid.seat(canonical, cellX + grid.x().cells(), cellZ), name + " one X lap on");
                    assertEquals(here.offset(lattice.getSkew(), 0, lattice.getZ().domainLength),
                            grid.seat(canonical, cellX, cellZ + grid.z().cells()), name + " one Z lap on");
                }
            }
        }
    }

    @Test
    void aCellOneLapAwayLiesAsFarFromTheOrigin() {
        for (IslandLapGrid grid : new IslandLapGrid[] {GRID, SKEWED}) {
            for (int cellX = -2; cellX < grid.x().cells() + 2; cellX++) {
                for (int cellZ = -2; cellZ < grid.z().cells() + 2; cellZ++) {
                    long here = grid.squaredCellsFromOrigin(cellX, cellZ);
                    String name = "cell " + cellX + ", " + cellZ;
                    assertEquals(here, grid.squaredCellsFromOrigin(cellX + grid.x().cells(), cellZ), name);
                    assertEquals(here, grid.squaredCellsFromOrigin(cellX, cellZ - grid.z().cells()), name);
                }
            }
        }
    }

    @Test
    void onASkewedGridTheCentralIslandSitsOnTheOriginCopyNearestTheWindowInBlocks() {
        for (int cellX = -2; cellX < SKEWED.x().cells() + 2; cellX++) {
            for (int cellZ = -2; cellZ < SKEWED.z().cells() + 2; cellZ++) {
                double middleZ = (cellZ + 0.5) * SKEWED.z().cellBlocks();
                double middleX = SKEWED.blockX((cellX + 0.5) * SKEWED.x().cellBlocks(), middleZ);
                assertEquals(nearestOriginCopy(middleX, middleZ).atY(CENTRAL_Y),
                        SKEWED.seatNearOrigin(CENTRAL, cellX, cellZ), "cell " + cellX + ", " + cellZ);
            }
        }
    }

    @Test
    void onASkewedGridTheInnerVoidIsRoundInBlocks() {
        for (int cellX = 0; cellX < SKEWED.x().cells(); cellX++) {
            for (int cellZ = 0; cellZ < SKEWED.z().cells(); cellZ++) {
                BlockPos canonical = canonicalIn(SKEWED, cellX, cellZ);
                BlockPos copy = nearestOriginCopy(canonical.getX(), canonical.getZ());
                long x = (long) canonical.getX() - copy.getX();
                long z = (long) canonical.getZ() - copy.getZ();
                assertEquals(x * x + z * z, SKEWED.squaredFromNearestOrigin(canonical),
                        "island " + canonical + " from the origin copy " + copy);
            }
        }
    }

    @Test
    void anUnskewedWindowReachesOneCellAlongX() {
        assertEquals(1, GRID.getReachCellsX());
    }

    @Test
    void aSkewedWindowReachesEveryPointWithinOneCellOfItsOwn() {
        double reachBlocks = Math.min(SKEWED.x().cellBlocks(), SKEWED.z().cellBlocks());
        int reach = SKEWED.getReachCellsX();
        int checked = 0;
        for (int cellX = 0; cellX < SKEWED.x().cells(); cellX += 3) {
            for (int cellZ = 0; cellZ < SKEWED.z().cells(); cellZ += 3) {
                double pointZ = (cellZ + 0.5) * SKEWED.z().cellBlocks();
                double pointX = SKEWED.blockX((cellX + 0.5) * SKEWED.x().cellBlocks(), pointZ);
                for (int i = -SAMPLES_PER_CELL * 2; i <= SAMPLES_PER_CELL * 2; i++) {
                    for (int k = -SAMPLES_PER_CELL * 2; k <= SAMPLES_PER_CELL * 2; k++) {
                        double otherX = pointX + i * reachBlocks / SAMPLES_PER_CELL;
                        double otherZ = pointZ + k * reachBlocks / SAMPLES_PER_CELL;
                        if (Math.hypot(otherX - pointX, otherZ - pointZ) > reachBlocks) {
                            continue;
                        }

                        int otherCell = (int) Math.floor(SKEWED.frameX(otherX, otherZ) / SKEWED.x().cellBlocks());
                        assertTrue(Math.abs(otherCell - cellX) <= reach, "cell " + cellX + ", " + cellZ + " misses "
                                + otherX + ", " + otherZ + " in cell " + otherCell);
                        checked++;
                    }
                }
            }
        }

        assertTrue(checked > 0, "no point lay within a cell of a window, the test measures nothing");
    }

    private static BlockPos canonicalIn(IslandLapGrid grid, int cellX, int cellZ) {
        double blockZ = (cellZ + 0.25) * grid.z().cellBlocks();
        double blockX = grid.blockX((cellX + 0.75) * grid.x().cellBlocks(), blockZ);
        return new BlockPos((int) blockX, CENTRAL_Y, (int) blockZ);
    }

    private static BlockPos nearestOriginCopy(double x, double z) {
        BlockPos nearest = BlockPos.ZERO;
        double best = Double.MAX_VALUE;
        for (int lapsX = -COPY_REACH_LAPS; lapsX <= COPY_REACH_LAPS; lapsX++) {
            for (int lapsZ = -COPY_REACH_LAPS; lapsZ <= COPY_REACH_LAPS; lapsZ++) {
                int copyX = lapsX * SKEWED_LATTICE.getX().domainLength + lapsZ * SKEWED_LATTICE.getSkew();
                int copyZ = lapsZ * SKEWED_LATTICE.getZ().domainLength;
                double squared = (x - copyX) * (x - copyX) + (z - copyZ) * (z - copyZ);
                if (squared < best) {
                    best = squared;
                    nearest = new BlockPos(copyX, 0, copyZ);
                }
            }
        }

        return nearest;
    }
}
