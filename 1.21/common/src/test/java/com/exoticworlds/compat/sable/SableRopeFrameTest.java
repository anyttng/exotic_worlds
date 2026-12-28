package com.exoticworlds.compat.sable;

import static com.exoticworlds.compat.CompatFoldFixture.PER_AXIS;
import static com.exoticworlds.compat.CompatFoldFixture.WORLD_BLOCKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;

import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle.AttachmentPoint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

class SableRopeFrameTest {
    private static final double ROPE_Y = 70.0;
    private static final double ROPE_Z = 10.0;
    private static final double BODY_Y = 80.0;

    private static final UUID BODY_AT_START = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BODY_AT_END = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID BODY_ELSEWHERE = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final BlockPos ANY_BLOCK = new BlockPos(250, 70, 10);

    private static final List<Vector3d> NEAR_SIDE_CHAIN = chain(250.0, 252.0, 254.0);
    private static final List<Vector3d> FAR_SIDE_CHAIN = chain(-254.0, -252.0, -250.0);

    private static List<Vector3d> chain(double... xs) {
        List<Vector3d> points = new ArrayList<>();
        for (double x : xs) {
            points.add(at(x));
        }
        return points;
    }

    private static Vector3d at(double x) {
        return new Vector3d(x, ROPE_Y, ROPE_Z);
    }

    private static Vec3 bodyAt(double x) {
        return new Vec3(x, BODY_Y, ROPE_Z);
    }

    private static SableRope ropeBetween(@Nullable UUID start, @Nullable UUID end) {
        return point -> new SableRopeEnd(point == AttachmentPoint.END ? end : start, ANY_BLOCK);
    }

    @Test
    void aPinAcrossTheSeamIsSeatedOnTheChainsSide() {
        assertEquals(at(-254.0 + WORLD_BLOCKS),
                SableRopeFrame.seatPin(PER_AXIS, NEAR_SIDE_CHAIN, AttachmentPoint.END, at(-254.0)));
        assertEquals(at(254.0 - WORLD_BLOCKS),
                SableRopeFrame.seatPin(PER_AXIS, FAR_SIDE_CHAIN, AttachmentPoint.START, at(254.0)));
    }

    @Test
    void thePinIsSeatedBesideTheEndItNames() {
        Vector3d fartherThanHalfFromTheEndOnly = at(-4.0);

        assertEquals(at(-4.0 + WORLD_BLOCKS), SableRopeFrame.seatPin(PER_AXIS, NEAR_SIDE_CHAIN, AttachmentPoint.END,
                fartherThanHalfFromTheEndOnly));
        assertSame(fartherThanHalfFromTheEndOnly, SableRopeFrame.seatPin(PER_AXIS, NEAR_SIDE_CHAIN,
                AttachmentPoint.START, fartherThanHalfFromTheEndOnly));
    }

    @Test
    void anUnwrappedWorldAndAnEmptyChainGiveThePinBackByIdentity() {
        Vector3d across = at(-254.0);

        assertSame(across, SableRopeFrame.seatPin(null, NEAR_SIDE_CHAIN, AttachmentPoint.END, across));
        assertSame(across, SableRopeFrame.seatPin(WorldFolds.NOOP, NEAR_SIDE_CHAIN, AttachmentPoint.END, across));
        assertSame(across, SableRopeFrame.seatPin(PER_AXIS, List.of(), AttachmentPoint.END, across));
    }

    @Test
    void aRopeBelongsToTheGroupThroughEitherBody() {
        SableRope rope = ropeBetween(BODY_AT_START, BODY_AT_END);

        assertSame(AttachmentPoint.START, SableRopeFrame.shiftedPointOf(rope, Set.of(BODY_AT_START)));
        assertSame(AttachmentPoint.END, SableRopeFrame.shiftedPointOf(rope, Set.of(BODY_AT_END)));
        assertNull(SableRopeFrame.shiftedPointOf(rope, Set.of(BODY_ELSEWHERE)));
    }

    @Test
    void aRopeBetweenBlocksAndARopeWithoutEndsNeverJoinAShiftedGroup() {
        assertNull(SableRopeFrame.shiftedPointOf(ropeBetween(null, null), Set.of(BODY_AT_START, BODY_AT_END)));
        assertNull(SableRopeFrame.shiftedPointOf(point -> null, Set.of(BODY_AT_START, BODY_AT_END)));
    }

    @Test
    void aLappedBodyMovesTheWholeChainByOneLapAndOnlyOnce() {
        List<Vector3d> chain = chain(-10.0, 120.0, 250.0);
        Vec3 bodyAfterItsLap = bodyAt(251.5 - WORLD_BLOCKS);

        assertTrue(SableRopeFrame.tryReseat(PER_AXIS, chain, AttachmentPoint.END, bodyAfterItsLap));
        assertEquals(chain(-10.0 - WORLD_BLOCKS, 120.0 - WORLD_BLOCKS, 250.0 - WORLD_BLOCKS), chain);

        assertFalse(SableRopeFrame.tryReseat(PER_AXIS, chain, AttachmentPoint.END, bodyAfterItsLap));
        assertEquals(at(250.0 - WORLD_BLOCKS), chain.getLast());
    }

    @Test
    void theReseatFollowsTheEndTheBodyHolds() {
        List<Vector3d> chain = chain(240.0, 250.0);

        assertTrue(SableRopeFrame.tryReseat(PER_AXIS, chain, AttachmentPoint.START, bodyAt(239.5 - WORLD_BLOCKS)));
        assertEquals(chain(240.0 - WORLD_BLOCKS, 250.0 - WORLD_BLOCKS), chain);
    }

    @Test
    void aBodyStillOnTheChainsSideLeavesTheChainWhereItIs() {
        List<Vector3d> chain = chain(240.0, 250.0);

        assertFalse(SableRopeFrame.tryReseat(PER_AXIS, chain, AttachmentPoint.END, bodyAt(251.5)));
        assertEquals(chain(240.0, 250.0), chain);
    }
}
