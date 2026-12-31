package com.exoticworlds.shape.flat.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.NetherScales;
import com.exoticworlds.core.world.WorldLoopSizes;

class FlatNetherScalesTest {
    private static final List<Integer> WIDTHS_CHUNKS = List.of(16, 17, 20, 32, 64, 81, 128, 160, 1009, 4096);

    private static List<Integer> allowedNaive(int overworldWidthChunks) {
        List<Integer> allowed = new ArrayList<>();
        for (int scale = 1; scale <= overworldWidthChunks; scale++) {
            if (overworldWidthChunks % scale == 0 && overworldWidthChunks / scale >= WorldLoopSizes.MIN_WIDTH_CHUNKS) {
                allowed.add(scale);
            }
        }
        return allowed;
    }

    private static List<Integer> allowedFor(int widthChunks) {
        return FlatNetherScales.allowedFor(widthChunks, widthChunks, FlatShape.NO_SKEW);
    }

    @Nested
    class AllowedScales {
        @Test
        void matchTheExhaustiveReferenceOnEveryWidthShape() {
            for (int widthChunks : WIDTHS_CHUNKS) {
                assertEquals(allowedNaive(widthChunks), allowedFor(widthChunks), () -> "width " + widthChunks);
            }
        }

        @Test
        void everyAllowedScaleDividesTheWidthAndLeavesAWorkingNether() {
            for (int widthChunks : WIDTHS_CHUNKS) {
                for (int scale : allowedFor(widthChunks)) {
                    assertEquals(0, widthChunks % scale, "width " + widthChunks + " scale " + scale);
                    assertTrue(widthChunks / scale >= WorldLoopSizes.MIN_WIDTH_CHUNKS,
                            "width " + widthChunks + " scale " + scale + " leaves too narrow a nether");
                }
            }
        }

        @Test
        void theSmallestWorldAdmitsOnlyOneToOne() {
            assertEquals(List.of(1), allowedFor(WorldLoopSizes.MIN_WIDTH_CHUNKS));
            assertEquals(List.of(1), allowedFor(WorldLoopSizes.MIN_WIDTH_CHUNKS - 2));
        }

        @Test
        void vanillasEightToOneNeedsAWorldEightMinimumsWide() {
            assertTrue(allowedFor(8 * WorldLoopSizes.MIN_WIDTH_CHUNKS).contains(NetherScales.DEFAULT));
            assertFalse(allowedFor(8 * WorldLoopSizes.MIN_WIDTH_CHUNKS - 16).contains(NetherScales.DEFAULT));
        }
    }

    @Nested
    class TwoWidths {
        @Test
        void matchTheExhaustiveReferenceOfBothAxes() {
            for (int xWidthChunks : WIDTHS_CHUNKS) {
                for (int zWidthChunks : WIDTHS_CHUNKS) {
                    List<Integer> expected = new ArrayList<>(allowedNaive(xWidthChunks));
                    expected.retainAll(allowedNaive(zWidthChunks));
                    assertEquals(expected, FlatNetherScales.allowedFor(xWidthChunks, zWidthChunks, FlatShape.NO_SKEW),
                            () -> "widths " + xWidthChunks + " x " + zWidthChunks);
                    assertEquals(expected, FlatNetherScales.allowedFor(zWidthChunks, xWidthChunks, FlatShape.NO_SKEW),
                            () -> "widths " + zWidthChunks + " x " + xWidthChunks);
                }
            }
        }

        @Test
        void theNarrowerAxisCapsTheScale() {
            assertEquals(List.of(1, 2), FlatNetherScales.allowedFor(32, 1024, FlatShape.NO_SKEW));
            assertEquals(2, NetherScales.normalize(NetherScales.DEFAULT,
                    FlatNetherScales.allowedFor(32, 1024, FlatShape.NO_SKEW)));
        }

        @Test
        void aScaleMustDivideBothWidths() {
            assertEquals(List.of(1, 2, 4), FlatNetherScales.allowedFor(128, 100, FlatShape.NO_SKEW));
            assertEquals(4, NetherScales.normalize(NetherScales.DEFAULT,
                    FlatNetherScales.allowedFor(128, 100, FlatShape.NO_SKEW)));
        }
    }

    @Nested
    class Skew {
        @Test
        void everyAllowedScaleDividesTheSkewToo() {
            for (int skewChunks = -64; skewChunks <= 64; skewChunks++) {
                for (int scale : FlatNetherScales.allowedFor(256, 128, skewChunks)) {
                    assertEquals(0, skewChunks % scale, "skew " + skewChunks + " scale " + scale);
                }
            }
        }

        @Test
        void theSkewNarrowsTheScalesTheWidthsAllow() {
            assertEquals(List.of(1, 2, 4), FlatNetherScales.allowedFor(256, 256, 4));
            assertEquals(List.of(1), FlatNetherScales.allowedFor(256, 256, 5));
            assertEquals(List.of(1, 2), FlatNetherScales.allowedFor(256, 256, -6));
            assertEquals(4, NetherScales.normalize(NetherScales.DEFAULT, FlatNetherScales.allowedFor(256, 256, 4)));
        }
    }
}
