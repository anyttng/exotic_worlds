package com.exoticworlds.compat.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;

class WorldCopiesTest {
    private static final int MIN_CHUNK = -16;
    private static final int MAX_CHUNK = 16;
    private static final int LOWER = -256;
    private static final int WIDTH_BLOCKS = 512;
    private static final int SKEW_CHUNKS = 16;
    private static final int SKEW_BLOCKS = 256;

    private static final WorldFold TORUS = MapFolds.torus(MIN_CHUNK, MAX_CHUNK);
    private static final WorldFold LATTICE = MapFolds.latticeTorus(MIN_CHUNK, MAX_CHUNK, SKEW_CHUNKS);
    private static final WorldFold CYLINDER = MapFolds.cylinder(MIN_CHUNK, MAX_CHUNK);
    private static final WorldFold CUBOID = MapFolds.cuboid(2, 3, 2);

    @Test
    void aViewWiderThanThePlainTorusMeetsEveryCopyOnTheGrid() {
        List<WorldCopies.Copy> copies = WorldCopies.meeting(TORUS, -1000, -1000, 1000, 1000);
        assertEquals(WorldCopies.IDENTITY, copies.get(0), "the world itself is not the first copy");
        assertEquals(expected(0, true, -1000, -1000, 1000, 1000), new HashSet<>(copies),
                "-1000..999 on a 512-block torus is not copies -2..2 on both axes");
    }

    @Test
    void theRowPastTheZSeamOfALatticeTorusIsMovedByTheSkew() {
        Set<WorldCopies.Copy> copies = new HashSet<>(WorldCopies.meeting(LATTICE, LOWER, 256, 256, 768));
        assertEquals(Set.of(new WorldCopies.Copy(-SKEW_BLOCKS, WIDTH_BLOCKS), new WorldCopies.Copy(SKEW_BLOCKS, WIDTH_BLOCKS)), copies,
                "the row above the world is not the two copies a skew of 256 puts over -256..255");
        assertFalse(copies.contains(new WorldCopies.Copy(0, WIDTH_BLOCKS)), "a copy straight above the world exists");
    }

    @Test
    void aViewWiderThanALatticeTorusMeetsEveryLatticeCopy() {
        assertEquals(expected(SKEW_BLOCKS, true, -1500, -1300, 1700, 1100),
                new HashSet<>(WorldCopies.meeting(LATTICE, -1500, -1300, 1700, 1100)),
                "a wide view on the lattice torus is not the lattice's own copies");
    }

    @Test
    void aCylinderMeetsCopiesAlongItsLoopedAxisAlone() {
        assertEquals(expected(0, false, -1000, -50000, 1000, 50000),
                new HashSet<>(WorldCopies.meeting(CYLINDER, -1000, -50000, 1000, 50000)),
                "a cylinder met a copy along Z");
    }

    @Test
    void anUnshapedWorldIsItsOwnOnlyCopy() {
        assertEquals(List.of(WorldCopies.IDENTITY), WorldCopies.meeting(null, -40000000, -40000000, 40000000, 40000000));
        assertEquals(List.of(), WorldCopies.meeting(TORUS, 10, 0, 10, 100), "an empty view met a copy");
    }

    @Test
    void thePiecesOfAViewCoverItOnceInsideTheWorld() {
        for (WorldFold shape : List.of(TORUS, LATTICE, CYLINDER)) {
            List<WorldCopies.Piece> pieces = WorldCopies.pieces(shape, -1100, -900, 1300, 700);
            long area = 0;
            for (WorldCopies.Piece piece : pieces) {
                area += (long) (piece.maxX() - piece.minX()) * (piece.maxZ() - piece.minZ());
                assertTrue(piece.minX() >= LOWER && piece.maxX() <= LOWER + WIDTH_BLOCKS, "a piece left the world on X");
            }

            assertEquals(2400L * 1600L, area, "the pieces do not cover the view exactly once");
        }
    }

    @Test
    void aLatticePieceIsTheViewMovedBackByItsOwnCopy() {
        assertEquals(Set.of(
                        new WorldCopies.Piece(new WorldCopies.Copy(-SKEW_BLOCKS, WIDTH_BLOCKS), 0, LOWER, 256, 256),
                        new WorldCopies.Piece(new WorldCopies.Copy(SKEW_BLOCKS, WIDTH_BLOCKS), LOWER, LOWER, 0, 256)),
                new HashSet<>(WorldCopies.pieces(LATTICE, LOWER, 256, 256, 768)),
                "the row above maps onto the world shifted by the skew, not straight down");
    }

    @Test
    void anUnshapedWorldKeepsTheViewAsItsOnePiece() {
        assertEquals(List.of(new WorldCopies.Piece(WorldCopies.IDENTITY, 15040, 7, 15104, 71)),
                WorldCopies.pieces(null, 15040, 7, 15104, 71));
    }

    @Test
    void aCopyListWiderThanTheViewClipsToTheSamePiecesAsTheShape() {
        for (WorldFold shape : List.of(TORUS, LATTICE, CYLINDER)) {
            WorldCopies.Window view = WorldCopies.Window.of(shape, -5000, -5000, 5000, 5000)
                    .within(-1100, -900, 1300, 700);
            assertEquals(new HashSet<>(WorldCopies.pieces(shape, -1100, -900, 1300, 700)),
                    new HashSet<>(view.getPieces()),
                    "a copy that misses the view left a piece, or one that meets it lost its piece");
            assertEquals(new HashSet<>(WorldCopies.meeting(shape, -1100, -900, 1300, 700)),
                    new HashSet<>(view.getMeetingCopies()),
                    "the wide list kept a copy the view does not meet");
        }
    }

    @Test
    void aWindowAnswersARectangleInsideItWithItsOwnCopies() {
        WorldCopies.Window window = WorldCopies.Window.of(LATTICE, -2000, -2000, 2000, 2000);
        assertSame(window.copies(), window.copiesFor(-300, 200, 400, 900), "the window asked the shape again");
    }

    @Test
    void aWindowAsksTheShapeForARectangleReachingPastIt() {
        WorldCopies.Window window = WorldCopies.Window.of(LATTICE, -100, -100, 100, 100);
        assertEquals(WorldCopies.meeting(LATTICE, 50, 50, 900, 900), window.copiesFor(50, 50, 900, 900),
                "the window answered a rectangle it does not hold with its own copies");
        assertEquals(Set.of(WorldCopies.IDENTITY, new WorldCopies.Copy(SKEW_BLOCKS, WIDTH_BLOCKS)),
                new HashSet<>(window.within(50, 50, 200, 300).getMeetingCopies()),
                "50..199 x 50..299 meets the world and the row above it, whose copy at 0..511 is moved by the skew");
    }

    @Test
    void thePlainTorusSeamsAreTheWorldsEdgesOnBothAxes() {
        List<WorldCopies.Edge> seams = WorldCopies.seams(TORUS, -300, -300, 300, 300);
        assertEquals(Set.of(LOWER, LOWER + WIDTH_BLOCKS), verticalAt(seams, -300, 300), "the X seams are not at -256 and 256");
        assertEquals(Set.of(LOWER, LOWER + WIDTH_BLOCKS), horizontalAt(seams), "the Z seams are not at -256 and 256");
    }

    @Test
    void theLatticeXSeamsPastTheZSeamAreMovedByTheSkew() {
        List<WorldCopies.Edge> seams = WorldCopies.seams(LATTICE, -300, -300, 300, 700);
        assertEquals(Set.of(LOWER, LOWER + WIDTH_BLOCKS), verticalAt(seams, LOWER, 256), "the world's own X seams moved");
        assertEquals(Set.of(0), verticalAt(seams, 256, 700), "the row above does not put its X seam at -256 + 256 = 0");
    }

    @Test
    void aCylinderHasNoSeamAcrossZ() {
        List<WorldCopies.Edge> seams = WorldCopies.seams(CYLINDER, -300, -5000, 300, 5000);
        assertEquals(Set.of(), horizontalAt(seams), "a cylinder drew a Z seam");
        assertEquals(Set.of(LOWER, LOWER + WIDTH_BLOCKS), verticalAt(seams, -5000, 5000), "a cylinder lost its X seams");
    }

    @Test
    void aCuboidIsItsOwnOnlyCopyForAnyWindow() {
        for (WorldCopies.Window window : MapFolds.windows(CUBOID)) {
            List<WorldCopies.Copy> expected = window.minX() < window.maxX() ? List.of(WorldCopies.IDENTITY) : List.of();
            assertEquals(expected, window.copies(), "a cuboid met a copy other than the net itself");
        }

        assertEquals(List.of(WorldCopies.IDENTITY), WorldCopies.meeting(CUBOID, 40, 40, 50, 50),
                "a window inside the net met another copy");
    }

    @Test
    void aCuboidKeepsTheWindowAsItsOnePiece() {
        assertEquals(List.of(new WorldCopies.Piece(WorldCopies.IDENTITY, -300, -200, 500, 400)),
                WorldCopies.pieces(CUBOID, -300, -200, 500, 400), "the window over the net was cut or moved");
    }

    @Test
    void theSeamsOfAWindowOverTheWholeNetAreItsOutline() {
        assertEquals(Set.of(
                        new WorldCopies.Edge(32, 0, 64, 0), new WorldCopies.Edge(96, 32, 128, 32),
                        new WorldCopies.Edge(32, 0, 32, 32), new WorldCopies.Edge(0, 32, 32, 32),
                        new WorldCopies.Edge(64, 0, 64, 32), new WorldCopies.Edge(64, 32, 96, 32),
                        new WorldCopies.Edge(32, 112, 64, 112), new WorldCopies.Edge(96, 80, 128, 80),
                        new WorldCopies.Edge(32, 80, 32, 112), new WorldCopies.Edge(0, 80, 32, 80),
                        new WorldCopies.Edge(64, 80, 64, 112), new WorldCopies.Edge(64, 80, 96, 80),
                        new WorldCopies.Edge(0, 32, 0, 80), new WorldCopies.Edge(128, 32, 128, 80)),
                new HashSet<>(WorldCopies.seams(CUBOID, -10, -10, 200, 200)),
                "the seams over a 32 x 48 x 32 net are not the 14 sides of its seven glued pairs");
    }

    @Test
    void theSeamsOfAWindowOverPartOfTheNetAreTheOutlineInsideIt() {
        assertEquals(Set.of(new WorldCopies.Edge(32, 0, 48, 0), new WorldCopies.Edge(32, 0, 32, 32),
                        new WorldCopies.Edge(0, 32, 32, 32), new WorldCopies.Edge(0, 32, 0, 48)),
                new HashSet<>(WorldCopies.seams(CUBOID, 0, 0, 48, 48)),
                "0..47 x 0..47 does not hold Top's north and west sides, West's north side and the head of its west side");
        assertEquals(List.of(), WorldCopies.seams(CUBOID, 40, 40, 50, 50), "a window inside Front drew a seam");
    }

    private static Set<WorldCopies.Copy> expected(int skewBlocks, boolean zLoops, int minX, int minZ, int maxX, int maxZ) {
        Set<WorldCopies.Copy> copies = new HashSet<>();
        int rows = zLoops ? 20 : 0;
        for (int row = -rows; row <= rows; row++) {
            for (int column = -20; column <= 20; column++) {
                int dx = column * WIDTH_BLOCKS + row * skewBlocks;
                int dz = row * WIDTH_BLOCKS;
                boolean meetsZ = !zLoops || (LOWER + dz < maxZ && LOWER + WIDTH_BLOCKS + dz > minZ);
                if (meetsZ && LOWER + dx < maxX && LOWER + WIDTH_BLOCKS + dx > minX) {
                    copies.add(new WorldCopies.Copy(dx, dz));
                }
            }
        }

        return copies;
    }

    private static Set<Integer> verticalAt(List<WorldCopies.Edge> seams, int fromZ, int toZ) {
        Set<Integer> xs = new HashSet<>();
        for (WorldCopies.Edge seam : seams) {
            if (seam.fromX() == seam.toX() && seam.fromZ() >= fromZ && seam.toZ() <= toZ) {
                xs.add(seam.fromX());
            }
        }

        return xs;
    }

    private static Set<Integer> horizontalAt(List<WorldCopies.Edge> seams) {
        Set<Integer> zs = new HashSet<>();
        for (WorldCopies.Edge seam : seams) {
            if (seam.fromZ() == seam.toZ()) {
                zs.add(seam.fromZ());
            }
        }

        return zs;
    }
}
