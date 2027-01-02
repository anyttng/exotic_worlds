package com.exoticworlds.compat.sable;

import static com.exoticworlds.compat.CompatFoldFixture.MIRRORED;
import static com.exoticworlds.compat.CompatFoldFixture.PER_AXIS;
import static com.exoticworlds.compat.CompatFoldFixture.WORLD_BLOCKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.DeckTransformation;

import dev.ryanhcode.sable.api.physics.constraint.FixedConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.object.box.BoxPhysicsObject;
import dev.ryanhcode.sable.companion.math.Pose3d;

import net.minecraft.world.phys.Vec3;

class SableMotorGoalTest {
    private static final Vector3dc ORIGIN = new Vector3d();
    private static final Vector3dc UP = new Vector3d(0.0, 1.0, 0.0);
    private static final Quaterniondc IDENTITY = new Quaterniond();
    private static final Quaterniondc QUARTER_TURN = new Quaterniond().rotateY(Math.PI / 2.0);
    private static final Vector3dc HALF_EXTENTS = new Vector3d(0.5);
    private static final double MASS = 1.0;
    private static final double HEIGHT = 70.0;
    private static final Vector3dc GOAL_NEAR_THE_SEAM = new Vector3d(250.0, HEIGHT, 3.0);
    private static final Vector3dc GOAL_ACROSS_THE_SEAM = new Vector3d(-240.0, HEIGHT, 3.0);
    private static final Vector3dc BODY_ACROSS_THE_SEAM = new Vector3d(-250.0, HEIGHT, 3.0);
    private static final Vector3dc BODY_ON_THE_SAME_HALF = new Vector3d(240.0, HEIGHT, 3.0);
    private static final Vector3dc ONE_LAP_BACK = new Vector3d(-WORLD_BLOCKS, 0.0, 0.0);
    private static final Vector3dc ANCHOR_PUTTING_THE_GOAL_ON_THE_BODY = new Vector3d(-500.0, 0.0, 0.0);
    private static final double STIFFNESS = 10.0;
    private static final double DAMPING = 2.0;
    private static final double MAX_FORCE = 100.0;
    private static final int ANGULAR_ORDINAL = SableMotorGoal.LINEAR_AXES;
    private static final double EPSILON = 1.0e-9;
    private static final int X_ONLY = 0b001;
    private static final int X_AND_Z = 0b101;
    private static final int ALL_LINEAR = 0b111;

    private static final class LiveBox extends BoxPhysicsObject {
        private boolean isDropped;

        LiveBox(Vector3dc position) {
            super(poseAt(position), HALF_EXTENTS, MASS);
        }

        @Override
        public boolean isRemoved() {
            return this.isDropped;
        }

        void moveBy(Vector3dc offset) {
            ((Pose3d) getPose()).position().add(offset);
        }

        void drop() {
            this.isDropped = true;
        }
    }

    private static boolean isNeverPlot(Vector3dc position) {
        return false;
    }

    private static Pose3d poseAt(Vector3dc position) {
        Pose3d pose = new Pose3d();
        pose.position().set(position);
        return pose;
    }

    private static SableMotorGoal goalOver(LiveBox body, Vector3dc staticAnchor, Quaterniondc orientation) {
        return goalOn(anchorOver(body, staticAnchor, orientation));
    }

    private static SableStaticAnchor anchorOver(LiveBox body, Vector3dc staticAnchor, Quaterniondc orientation) {
        return new SableStaticAnchor(PER_AXIS, SableMotorGoalTest::isNeverPlot, body, true,
                new FixedConstraintConfiguration(staticAnchor, ORIGIN, orientation));
    }

    private static SableMotorGoal goalOn(SableStaticAnchor anchor) {
        SableMotorGoal goal = SableMotorGoal.of(anchor);
        assertNotNull(goal);
        return goal;
    }

    private static void aimAt(SableMotorGoal goal, Vector3dc target) {
        for (int axis = 0; axis < SableMotorGoal.LINEAR_AXES; axis++) {
            assertTrue(goal.tryRecord(axis, target.get(axis), STIFFNESS, DAMPING, false, MAX_FORCE));
        }
    }

    private static void aimAndSeat(SableMotorGoal goal, Vector3dc target) {
        for (int axis = 0; axis < SableMotorGoal.LINEAR_AXES; axis++) {
            assertTrue(goal.tryRecord(axis, target.get(axis), STIFFNESS, DAMPING, false, MAX_FORCE));
            goal.reseat();
        }
    }

    @Test
    void recordRefusesAnOrdinalOutsideTheLinearAxes() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);

        assertFalse(goal.tryRecord(ANGULAR_ORDINAL, 0.0, STIFFNESS, DAMPING, false, MAX_FORCE));
        assertFalse(goal.tryRecord(-1, 0.0, STIFFNESS, DAMPING, false, MAX_FORCE));
    }

    @Test
    void recordKeepsEveryFieldOfTheAxis() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);

        assertTrue(goal.tryRecord(1, HEIGHT, STIFFNESS, DAMPING, true, MAX_FORCE));

        assertEquals(HEIGHT, goal.getSeatedTarget(1), 0.0);
        assertEquals(STIFFNESS, goal.getStiffness(1), 0.0);
        assertEquals(DAMPING, goal.getDamping(1), 0.0);
        assertTrue(goal.isForceLimited(1));
        assertEquals(MAX_FORCE, goal.getMaxForce(1), 0.0);
    }

    @Test
    void aSingleLinearWriteIsHandedOnAtOnce() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);

        goal.tryRecord(0, GOAL_NEAR_THE_SEAM.x(), STIFFNESS, DAMPING, false, MAX_FORCE);

        assertEquals(X_ONLY, goal.reseat());
        assertEquals(GOAL_NEAR_THE_SEAM.x() + ONE_LAP_BACK.x(), goal.getSeatedTarget(0), EPSILON);
    }

    @Test
    void anUnchangedSeatResendsNothing() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        aimAndSeat(goal, GOAL_NEAR_THE_SEAM);

        goal.tryRecord(1, HEIGHT + 1.0, STIFFNESS, DAMPING, false, MAX_FORCE);

        assertEquals(0, goal.reseat());
        assertEquals(HEIGHT + 1.0, goal.getSeatedTarget(1), EPSILON);
    }

    @Test
    void aChangedSeatResendsEveryWrittenAxis() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        aimAndSeat(goal, GOAL_NEAR_THE_SEAM);
        assertEquals(GOAL_NEAR_THE_SEAM.x() + ONE_LAP_BACK.x(), goal.getSeatedTarget(0), EPSILON);

        goal.tryRecord(0, GOAL_ACROSS_THE_SEAM.x(), STIFFNESS, DAMPING, false, MAX_FORCE);

        assertEquals(ALL_LINEAR, goal.reseat());
        assertEquals(GOAL_ACROSS_THE_SEAM.x(), goal.getSeatedTarget(0), EPSILON);
        assertEquals(HEIGHT, goal.getSeatedTarget(1), EPSILON);
        assertEquals(GOAL_NEAR_THE_SEAM.z(), goal.getSeatedTarget(2), EPSILON);
    }

    @Test
    void anAxisTheCallerNeverWroteIsNeverResent() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        goal.tryRecord(2, GOAL_NEAR_THE_SEAM.z(), STIFFNESS, DAMPING, false, MAX_FORCE);
        goal.reseat();

        goal.tryRecord(0, GOAL_NEAR_THE_SEAM.x(), STIFFNESS, DAMPING, false, MAX_FORCE);

        assertEquals(X_AND_Z, goal.reseat());
    }

    @Test
    void aChangedTargetRecomputesTheCorrection() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        aimAt(goal, GOAL_NEAR_THE_SEAM);
        assertEquals(ONE_LAP_BACK, goal.seatCorrection());

        aimAt(goal, GOAL_ACROSS_THE_SEAM);

        assertNull(goal.seatCorrection());
    }

    @Test
    void aBodyOnTheSameHalfNeedsNoCorrection() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ON_THE_SAME_HALF), ORIGIN, IDENTITY);
        aimAt(goal, GOAL_NEAR_THE_SEAM);

        assertNull(goal.seatCorrection());
    }

    @Test
    void aBodyAcrossTheSeamPullsTheGoalOneLapOver() {
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        aimAt(goal, GOAL_NEAR_THE_SEAM);

        assertEquals(ONE_LAP_BACK, goal.seatCorrection());
    }

    @Test
    void theCorrectionComesBackInTheConstraintFrame() {
        Vector3dc staticAnchor = new Vector3d(0.0, HEIGHT, 0.0);
        Vector3dc localTarget = QUARTER_TURN.transformInverse(new Vector3d(GOAL_NEAR_THE_SEAM).sub(staticAnchor));
        SableMotorGoal goal = goalOver(new LiveBox(BODY_ACROSS_THE_SEAM), staticAnchor, QUARTER_TURN);
        aimAt(goal, localTarget);

        Vector3d correction = goal.seatCorrection();

        assertNotNull(correction);
        Vector3d reseated = QUARTER_TURN.transform(correction.add(localTarget)).add(staticAnchor);
        Vec3 expected = PER_AXIS.nearestCopy(toVec3(BODY_ACROSS_THE_SEAM), toVec3(GOAL_NEAR_THE_SEAM));
        assertEquals(expected.x, reseated.x, EPSILON);
        assertEquals(expected.y, reseated.y, EPSILON);
        assertEquals(expected.z, reseated.z, EPSILON);
    }

    @Test
    void aMovedStaticFrameMovesTheGoalWithIt() {
        SableStaticAnchor anchor = anchorOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        SableMotorGoal goal = goalOn(anchor);
        aimAndSeat(goal, GOAL_NEAR_THE_SEAM);

        anchor.place(true, ANCHOR_PUTTING_THE_GOAL_ON_THE_BODY, IDENTITY);

        assertEquals(ALL_LINEAR, goal.reseat());
        assertEquals(GOAL_NEAR_THE_SEAM.x(), goal.getSeatedTarget(0), EPSILON);
    }

    @Test
    void anAnchorMoveBeforeAnyMotorSendsNothing() {
        SableStaticAnchor anchor = anchorOver(new LiveBox(BODY_ACROSS_THE_SEAM), ORIGIN, IDENTITY);
        SableMotorGoal goal = goalOn(anchor);

        anchor.place(true, GOAL_NEAR_THE_SEAM, IDENTITY);

        assertEquals(0, goal.reseat());
    }

    @Test
    void aLapTakenByBodyAndAnchorTogetherNeedsNoResend() {
        LiveBox body = new LiveBox(new Vector3d(257.0, HEIGHT, 3.0));
        SableStaticAnchor anchor = anchorOver(body, new Vector3d(255.0, HEIGHT, 3.0), IDENTITY);
        SableMotorGoal goal = goalOn(anchor);
        aimAndSeat(goal, new Vector3d(2.0, 0.0, 0.0));
        DeckTransformation lap = PER_AXIS.foldTransformation(toVec3(body.getPose().position()));

        body.moveBy(ONE_LAP_BACK);
        assertTrue(anchor.tryFollow(lap));

        assertEquals(0, goal.reseat());
        assertEquals(2.0, goal.getSeatedTarget(0), EPSILON);
    }

    @Test
    void aRemovedBodyGetsNoCorrection() {
        LiveBox body = new LiveBox(BODY_ACROSS_THE_SEAM);
        SableMotorGoal goal = goalOver(body, ORIGIN, IDENTITY);
        aimAt(goal, GOAL_NEAR_THE_SEAM);

        body.drop();

        assertNull(goal.seatCorrection());
    }

    @Test
    void aSeamThatMirrorsRefusesTheCorrection() {
        SableMotorGoal goal = goalOn(new SableStaticAnchor(MIRRORED, SableMotorGoalTest::isNeverPlot,
                new LiveBox(BODY_ACROSS_THE_SEAM), true, new FixedConstraintConfiguration(ORIGIN, ORIGIN, IDENTITY)));
        aimAt(goal, GOAL_NEAR_THE_SEAM);

        assertThrows(IllegalStateException.class, goal::seatCorrection);
    }

    @Test
    void aRotaryConstraintCarriesNoGoal() {
        assertNull(SableMotorGoal.of(new SableStaticAnchor(PER_AXIS, SableMotorGoalTest::isNeverPlot,
                new LiveBox(BODY_ACROSS_THE_SEAM), true, new RotaryConstraintConfiguration(ORIGIN, ORIGIN, UP, UP))));
    }

    @Test
    void aWorldOnTheSecondSideCarriesNoGoal() {
        assertNull(SableMotorGoal.of(new SableStaticAnchor(PER_AXIS, SableMotorGoalTest::isNeverPlot,
                new LiveBox(BODY_ACROSS_THE_SEAM), false, new FixedConstraintConfiguration(ORIGIN, ORIGIN, IDENTITY))));
    }

    private static Vec3 toVec3(Vector3dc vector) {
        return new Vec3(vector.x(), vector.y(), vector.z());
    }
}
