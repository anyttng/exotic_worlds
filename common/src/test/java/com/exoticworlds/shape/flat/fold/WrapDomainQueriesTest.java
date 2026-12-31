package com.exoticworlds.shape.flat.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class WrapDomainQueriesTest {
    private static final List<WrapDomain> LOOPED = List.of(
            new WrapDomain(-32, 32),
            new WrapDomain(-2, 3),
            new WrapDomain(0, 1),
            new WrapDomain(-48, 16));

    private static final WrapDomain NOOP = new WrapDomain.Noop();

    private static String in(WrapDomain domain) {
        return "in [" + domain.lowerBound + ", " + domain.upperBound + ")";
    }

    @Nested
    class FoldsOntoItself {
        @Test
        void agreesWithWhetherWrappingSuchARunRepeatsAPlace() {
            for (WrapDomain domain : LOOPED) {
                for (int runLength = 1; runLength <= 2 * domain.domainLength + 2; runLength++) {
                    int count = runLength;
                    Set<Integer> seen = new HashSet<>();
                    boolean repeats = false;
                    for (int step = 0; step < count; step++) {
                        repeats |= !seen.add(domain.fold(-7 + step));
                    }

                    boolean expected = repeats;
                    assertEquals(expected, domain.isFoldedOntoItself(count),
                            () -> "foldsOntoItself(" + count + ") " + in(domain));
                }
            }
        }

        @Test
        void aRunExactlyAWorldWideStillNamesEachPlaceOnce() {
            for (WrapDomain domain : LOOPED) {
                assertFalse(domain.isFoldedOntoItself(domain.domainLength), () -> "a full lap " + in(domain));
                assertTrue(domain.isFoldedOntoItself(domain.domainLength + 1), () -> "one past a full lap " + in(domain));
            }
        }

        @Test
        void disabledAxisNeverRepeatsHoweverLongTheRun() {
            assertFalse(NOOP.isFoldedOntoItself(1));
            assertFalse(NOOP.isFoldedOntoItself(60_000_000));
            assertFalse(NOOP.isFoldedOntoItself(Integer.MAX_VALUE));
        }
    }

    @Nested
    class StepsToCoverTheWorld {
        @Test
        void isTheFewestStepsThatReachHalfTheWorld() {
            for (WrapDomain domain : LOOPED) {
                int halfWorld = (domain.domainLength + 1) / 2;
                for (int stepSize = 1; stepSize <= 40; stepSize++) {
                    int step = stepSize;
                    int naive = 0;
                    while ((long) naive * step < halfWorld) {
                        naive++;
                    }

                    assertEquals(naive, domain.stepsToCoverTheWorld(step),
                            () -> "stepsToCoverTheWorld(" + step + ") " + in(domain));
                }
            }
        }

        @Test
        void oneStepFewerFallsShortOfHalfTheWorld() {
            for (WrapDomain domain : LOOPED) {
                int halfWorld = (domain.domainLength + 1) / 2;
                for (int stepSize = 1; stepSize <= 40; stepSize++) {
                    int step = stepSize;
                    int steps = domain.stepsToCoverTheWorld(step);

                    assertTrue((long) steps * step >= halfWorld,
                            () -> "stepsToCoverTheWorld(" + step + ") stops short " + in(domain));
                    assertTrue((long) (steps - 1) * step < halfWorld,
                            () -> "stepsToCoverTheWorld(" + step + ") overshoots " + in(domain));
                }
            }
        }

        @Test
        void disabledAxisIsNeverCovered() {
            for (int step : new int[] {1, 34, 4096}) {
                assertEquals(Integer.MAX_VALUE, NOOP.stepsToCoverTheWorld(step));
            }
        }

        @Test
        void aStepThatDoesNotAdvanceCoversNothing() {
            for (WrapDomain domain : LOOPED) {
                assertEquals(Integer.MAX_VALUE, domain.stepsToCoverTheWorld(0), () -> "a step of no width " + in(domain));
                assertEquals(Integer.MAX_VALUE, domain.stepsToCoverTheWorld(-8), () -> "a backwards step " + in(domain));
            }
        }
    }

    @Nested
    class MappingBetweenWorlds {
        private static final double DECLARED = 1.0 / 8.0;

        private final WrapDomain wide = new WrapDomain(-512, 512);
        private final WrapDomain narrow = new WrapDomain(-64, 64);

        @Test
        void twoClosedAxesTakeTheirOwnWidthsRatioWhateverTheDimensionsDeclare() {
            assertEquals(0.125, narrow.scaleFrom(wide, 3.0));
            assertEquals(8.0, wide.scaleFrom(narrow, 3.0));
        }

        @Test
        void anAxisWithoutAWidthKeepsTheScaleTheDimensionsDeclare() {
            assertEquals(DECLARED, narrow.scaleFrom(NOOP, DECLARED));
            assertEquals(DECLARED, NOOP.scaleFrom(wide, DECLARED));
            assertEquals(DECLARED, NOOP.scaleFrom(NOOP, DECLARED));
        }

        @Test
        void noWidthIsEverDividedBy() {
            for (WrapDomain destination : List.of(wide, NOOP)) {
                for (WrapDomain source : List.of(narrow, NOOP)) {
                    double scale = destination.scaleFrom(source, DECLARED);

                    assertTrue(Double.isFinite(scale),
                            () -> "scaleFrom gave " + scale + " crossing " + in(source) + " to " + in(destination));
                }
            }
        }
    }
}
