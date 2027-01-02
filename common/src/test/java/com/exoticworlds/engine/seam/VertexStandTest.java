package com.exoticworlds.engine.seam;

import static com.exoticworlds.engine.seam.VertexLoopWalk.ARC_STEPS;
import static com.exoticworlds.engine.seam.VertexLoopWalk.EAST;
import static com.exoticworlds.engine.seam.VertexLoopWalk.FOLD;
import static com.exoticworlds.engine.seam.VertexLoopWalk.LOOP_TURN_DEGREES;
import static com.exoticworlds.engine.seam.VertexLoopWalk.VERTEX;
import static com.exoticworlds.engine.seam.VertexLoopWalk.arcPoint;
import static com.exoticworlds.engine.seam.VertexLoopWalk.assertNear;
import static com.exoticworlds.engine.seam.VertexLoopWalk.mirrorAt;
import static com.exoticworlds.engine.seam.VertexLoopWalk.mirrorPoint;
import static com.exoticworlds.engine.seam.VertexLoopWalk.moveMirror;
import static com.exoticworlds.engine.seam.VertexLoopWalk.serverPointAt;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.exoticworlds.core.fold.transform.DeckTransformation;

import net.minecraft.world.phys.Vec3;

class VertexStandTest {
    private static final double FIRST_FACE_DEGREES = -90.0;
    private static final double FIRST_DEGREES = 44.0;
    private static final double ARC_STEP_DEGREES = 3.0;
    private static final double NEAR_RADIUS_BLOCKS = 8.93;
    private static final double FAR_RADIUS_BLOCKS = 25.4;
    private static final double EDGE_DISTANCE_BLOCKS = 0.006;
    private static final double[] QUADRANT_DEGREES = {-46.0, 44.0, 134.0};
    private static final int HEAD_TURNS = 3;
    private static final int RIDDEN_LOOPS = 2;
    private static final int STEPS_BESIDE_THE_VERTEX = 5000;
    private static final double REACH_BESIDE_THE_VERTEX_BLOCKS = 0.6;
    private static final long SEED = 2044L;

    private static Vec3 offset(double radiusBlocks, double degrees) {
        double radians = Math.toRadians(degrees);
        return VERTEX.add(radiusBlocks * Math.cos(radians), 0.0, radiusBlocks * Math.sin(radians));
    }

    private static Vec3 serverPoint(double radiusBlocks, double degrees) {
        double loops = Math.floor((degrees - FIRST_FACE_DEGREES) / LOOP_TURN_DEGREES);
        return offset(radiusBlocks, degrees - loops * LOOP_TURN_DEGREES);
    }

    private static ClientPosition walkedTo(double radiusBlocks, double degrees) {
        ClientPosition mirror = mirrorAt(offset(radiusBlocks, FIRST_DEGREES));
        int steps = (int) Math.ceil(Math.abs(degrees - FIRST_DEGREES) / ARC_STEP_DEGREES);
        for (int step = 1; step <= steps; step++) {
            moveMirror(mirror, offset(radiusBlocks, FIRST_DEGREES + (degrees - FIRST_DEGREES) * step / steps),
                    MirrorWriter.PLAYER_MOVE);
        }
        return mirror;
    }

    private static void assertHeadTurnsKeepTheMirror(double radiusBlocks, double degrees) {
        String pose = radiusBlocks + " blocks from the vertex at " + degrees + " degrees";
        ClientPosition mirror = walkedTo(radiusBlocks, degrees);
        Vec3 heading = mirror.orientation(FOLD).applyToDelta(EAST);
        for (int turn = 0; turn < HEAD_TURNS; turn++) {
            moveMirror(mirror, serverPoint(radiusBlocks, degrees), MirrorWriter.PLAYER_TURN);
            assertNear(offset(radiusBlocks, degrees), mirrorPoint(mirror), pose);
            assertNear(heading, mirror.orientation(FOLD).applyToDelta(EAST), "heading " + pose);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {-2, -1, 0, 1, 2})
    void aTurnOfTheHeadLeavesTheMirrorWhereTheLoopsPutIt(int loops) {
        for (double quadrant : QUADRANT_DEGREES) {
            double degrees = quadrant + loops * LOOP_TURN_DEGREES;
            double toTheEdge = 46.0 - Math.toDegrees(EDGE_DISTANCE_BLOCKS / NEAR_RADIUS_BLOCKS);
            assertHeadTurnsKeepTheMirror(NEAR_RADIUS_BLOCKS, degrees);
            assertHeadTurnsKeepTheMirror(FAR_RADIUS_BLOCKS, degrees);
            assertHeadTurnsKeepTheMirror(NEAR_RADIUS_BLOCKS, degrees + toTheEdge);
        }
    }

    @Test
    void aPassengersMirrorFollowsTheVehicleAroundTheVertex() {
        ClientPosition mirror = mirrorAt(arcPoint(0));
        for (int hop = 1; hop <= RIDDEN_LOOPS * ARC_STEPS; hop++) {
            moveMirror(mirror, serverPointAt(hop), MirrorWriter.PASSENGER);
            assertNear(arcPoint(hop), mirrorPoint(mirror), "hop " + hop);
        }
    }

    @Test
    void stepsBesideTheVertexLandTheServerOnTheGroundTheClientWalkedOnto() {
        Random random = new Random(SEED);
        double degrees = FIRST_DEGREES;
        Vec3 client = offset(REACH_BESIDE_THE_VERTEX_BLOCKS, degrees);
        Vec3 server = client;
        ClientPosition mirror = mirrorAt(client);
        for (int step = 1; step <= STEPS_BESIDE_THE_VERTEX; step++) {
            double radiusBlocks = REACH_BESIDE_THE_VERTEX_BLOCKS * Math.sqrt(random.nextDouble());
            double turned = 360.0 * random.nextDouble() - 180.0;
            degrees += turned;
            client = offset(radiusBlocks, degrees);
            moveMirror(mirror, client, MirrorWriter.PLAYER_MOVE);
            Vec3 to = FOLD.nearestCopy(server, mirror.toServerFrame(FOLD, client));
            server = new SeamStep(server, to).foldTransformation(FOLD, to).apply(to);

            assertNear(client, mirrorPoint(mirror), "mirror at step " + step);
            assertNear(serverPoint(radiusBlocks, degrees), server, "server at step " + step);
        }
    }

    @Test
    void aPlayerPutElsewhereDuringAStepIsNotCarriedAlongIt() {
        Vec3 from = serverPoint(NEAR_RADIUS_BLOCKS, 134.0);
        Vec3 elsewhere = serverPoint(FAR_RADIUS_BLOCKS, -60.0);

        assertEquals(DeckTransformation.IDENTITY, new SeamStep(from, from).foldTransformation(FOLD, elsewhere));
    }
}
