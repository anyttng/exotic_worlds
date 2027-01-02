package com.exoticworlds.compat.sable;

import static com.exoticworlds.compat.CompatFoldFixture.MIRRORED;
import static com.exoticworlds.compat.CompatFoldFixture.PER_AXIS;
import static com.exoticworlds.compat.CompatFoldFixture.WORLD_BLOCKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.function.Predicate;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.exoticworlds.core.fold.transform.DeckTransformation;

import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.object.box.BoxPhysicsObject;
import dev.ryanhcode.sable.companion.math.Pose3d;

import net.minecraft.world.phys.Vec3;

class SableStaticAnchorTest {
    private static final Vector3dc ORIGIN = new Vector3d();
    private static final Vector3dc UP = new Vector3d(0.0, 1.0, 0.0);
    private static final Quaterniondc IDENTITY = new Quaterniond();
    private static final Quaterniondc TURNED = new Quaterniond().rotateY(0.5);
    private static final Quaterniondc TILTED = new Quaterniond().rotateX(0.25);
    private static final Vector3dc PAST_THE_LINE = new Vector3d(256.5, 70.0, 3.0);
    private static final Vector3dc FOLDED = new Vector3d(256.5 - WORLD_BLOCKS, 70.0, 3.0);
    private static final Vector3dc BEFORE_THE_LINE = new Vector3d(255.0, 70.0, 3.0);
    private static final DeckTransformation LAP = PER_AXIS.foldTransformation(new Vec3(256.5, 70.0, 3.0));

    private static boolean isNeverPlot(Vector3dc position) {
        return false;
    }

    private static boolean isAlwaysPlot(Vector3dc position) {
        return true;
    }

    private static BoxPhysicsObject bodyAt(Vector3dc position, boolean isRemoved) {
        Pose3d pose = new Pose3d();
        pose.position().set(position);
        return new BoxPhysicsObject(pose, new Vector3d(0.5), 1.0) {
            @Override
            public boolean isRemoved() {
                return isRemoved;
            }
        };
    }

    private static SableStaticAnchor generic(boolean isFirst, Predicate<Vector3dc> plots) {
        return new SableStaticAnchor(PER_AXIS, plots, bodyAt(BEFORE_THE_LINE, false), isFirst,
                new GenericConstraintConfiguration(isFirst ? BEFORE_THE_LINE : ORIGIN, isFirst ? ORIGIN : BEFORE_THE_LINE,
                        TURNED, TILTED, Set.of()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void anAnchorPlacedFoldedComesBackBesideTheBody(boolean isFirst) {
        SableStaticAnchor anchor = generic(isFirst, SableStaticAnchorTest::isNeverPlot);

        assertEquals(PAST_THE_LINE, anchor.place(isFirst, FOLDED, IDENTITY));
        assertEquals(PAST_THE_LINE, anchor.getPosition());
        assertEquals(IDENTITY, anchor.getOrientation());
    }

    @Test
    void anAnchorAlreadyBesideTheBodyIsHandedBackItself() {
        assertSame(PAST_THE_LINE, generic(true, SableStaticAnchorTest::isNeverPlot).place(true, PAST_THE_LINE, IDENTITY));
    }

    @Test
    void theBodySideIsKeptAsGivenAndLeavesTheWorldAnchor() {
        SableStaticAnchor anchor = generic(true, SableStaticAnchorTest::isNeverPlot);

        assertSame(FOLDED, anchor.place(false, FOLDED, IDENTITY));
        assertEquals(FOLDED, anchor.getBodyAnchor());
        assertEquals(BEFORE_THE_LINE, anchor.getPosition());
        assertEquals(TURNED, anchor.getOrientation());
    }

    @Test
    void anAnchorThatWouldLandInAPlotStays() {
        assertSame(FOLDED, generic(true, SableStaticAnchorTest::isAlwaysPlot).place(true, FOLDED, IDENTITY));
    }

    @Test
    void aPlotAnchorTakesNoLap() {
        SableStaticAnchor anchor = generic(true, SableStaticAnchorTest::isAlwaysPlot);

        assertFalse(anchor.tryFollow(LAP));
        assertEquals(BEFORE_THE_LINE, anchor.getPosition());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aRotaryAnchorTakesTheLapOnItsOwnSideAlone(boolean isFirst) {
        SableStaticAnchor anchor = new SableStaticAnchor(PER_AXIS, SableStaticAnchorTest::isNeverPlot,
                bodyAt(PAST_THE_LINE, false), isFirst,
                new RotaryConstraintConfiguration(isFirst ? PAST_THE_LINE : ORIGIN, isFirst ? ORIGIN : PAST_THE_LINE,
                        UP, UP));

        assertTrue(anchor.tryFollow(LAP));

        assertEquals(new RotaryConstraintConfiguration(isFirst ? FOLDED : ORIGIN, isFirst ? ORIGIN : FOLDED, UP, UP),
                anchor.getSeatedConfiguration());
    }

    @Test
    void eachSideStartsFromItsOwnOrientation() {
        assertEquals(TURNED, generic(true, SableStaticAnchorTest::isNeverPlot).getOrientation());
        assertEquals(TILTED, generic(false, SableStaticAnchorTest::isNeverPlot).getOrientation());
        assertEquals(IDENTITY, new SableStaticAnchor(PER_AXIS, SableStaticAnchorTest::isNeverPlot,
                bodyAt(ORIGIN, false), false, new FixedConstraintConfiguration(ORIGIN, ORIGIN, TURNED)).getOrientation());
    }

    @Test
    void aRemovedBodySeatsNothing() {
        assertSame(FOLDED, SableStaticAnchor.seat(PER_AXIS, SableStaticAnchorTest::isNeverPlot,
                bodyAt(BEFORE_THE_LINE, true), ORIGIN, FOLDED));
    }

    @Test
    void aSeamThatMirrorsRefusesTheSeat() {
        assertThrows(IllegalStateException.class, () -> SableStaticAnchor.seat(MIRRORED, SableStaticAnchorTest::isNeverPlot,
                bodyAt(BEFORE_THE_LINE, false), ORIGIN, FOLDED));
    }
}
