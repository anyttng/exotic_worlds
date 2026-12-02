package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.WorldLoopBounds;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class ClientboundPacketRewritersHeadingTest {
    private static final double TOLERANCE = 1.0e-6;
    private static final int FACE_WIDTH_BLOCKS = 64;
    private static final int VIEW_DISTANCE_CHUNKS = 12;
    private static final int TORUS_WIDTH_IN_CHUNKS = 32;
    private static final int TELEPORT_ID = 3;

    private static final SeamTransform QUARTER_TURN_TO_THE_CLIENT =
            new SeamTransform(-1, 1, FACE_WIDTH_BLOCKS, -FACE_WIDTH_BLOCKS, true);
    private static final SeamTransform MIRROR_TO_THE_CLIENT = new SeamTransform(-1, 1, FACE_WIDTH_BLOCKS, 0);

    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(TORUS_WIDTH_IN_CHUNKS)));

    private static final double ANCHOR_X = 60.0;
    private static final Vec3 DESTINATION = new Vec3(58.5, 70.0, 2.5);
    private static final Vec3 STEP = new Vec3(3.0, 1.0, 0.0);
    private static final float YAW = 30.0F;
    private static final float PITCH = 12.0F;

    private static WorldFold standingOnACopy(SeamTransform toTheClient) {
        return (WorldFold) Proxy.newProxyInstance(
                WorldFold.class.getClassLoader(),
                new Class<?>[] {WorldFold.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "isPreservingLocalIndices" -> false;
                    case "getBlockLattice" -> WorldFolds.NOOP.getBlockLattice();
                    case "getChunkLattice" -> WorldFolds.NOOP.getChunkLattice();
                    case "nearestCopy" -> arguments[1];
                    case "foldTransformation" -> new DeckTransformation(toTheClient.inverse());
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static TranslationContext context(WorldFold fold) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(ANCHOR_X, 0.0, Level.OVERWORLD, null, fold);
        return new TranslationContext(
                fold,
                clientPosition,
                size -> {
                    throw new UnsupportedOperationException();
                },
                Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS,
                VIEW_DISTANCE_CHUNKS,
                entityId -> null,
                entityId -> null,
                () -> {
                });
    }

    private static ClientboundPlayerPositionPacket teleport(Vec3 position, Set<RelativeMovement> relatives) {
        return new ClientboundPlayerPositionPacket(
                position.x, position.y, position.z, YAW, PITCH, relatives, TELEPORT_ID);
    }

    private static void assertClose(Vec3 expected, Vec3 actual, String what) {
        assertEquals(expected.x, actual.x, TOLERANCE, what + " on x");
        assertEquals(expected.y, actual.y, TOLERANCE, what + " on y");
        assertEquals(expected.z, actual.z, TOLERANCE, what + " on z");
    }

    @Test
    void aTeleportToAQuarterTurnCopyCarriesTheHeadingTurned() {
        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, Set.of()), context(standingOnACopy(QUARTER_TURN_TO_THE_CLIENT)));

        assertEquals(YAW + 90.0F, sent.getYRot());
        assertEquals(PITCH, sent.getXRot());
        assertEquals(Set.of(), sent.getRelativeArguments());
    }

    @Test
    void aTeleportToAMirroredCopyCarriesTheHeadingReflected() {
        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, Set.of()), context(standingOnACopy(MIRROR_TO_THE_CLIENT)));

        assertEquals(-YAW, sent.getYRot());
    }

    @Test
    void aRelativeTurnIsReversedOnlyByAMirror() {
        Set<RelativeMovement> relatives = Set.of(RelativeMovement.Y_ROT);

        ClientboundPlayerPositionPacket turned = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, relatives), context(standingOnACopy(QUARTER_TURN_TO_THE_CLIENT)));
        ClientboundPlayerPositionPacket mirrored = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, relatives), context(standingOnACopy(MIRROR_TO_THE_CLIENT)));

        assertEquals(YAW, turned.getYRot());
        assertEquals(-YAW, mirrored.getYRot());
    }

    @Test
    void aRelativeStepOnAQuarterTurnCopyIsTakenAlongTheTurnedAxis() {
        TranslationContext context = context(standingOnACopy(QUARTER_TURN_TO_THE_CLIENT));

        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(STEP, Set.of(RelativeMovement.X, RelativeMovement.Y, RelativeMovement.Z)), context);

        assertClose(new Vec3(0.0, STEP.y, STEP.x), new Vec3(sent.getX(), sent.getY(), sent.getZ()), "the step");
        assertEquals(ANCHOR_X, context.clientPosition().getX(), TOLERANCE);
        assertEquals(STEP.x, context.clientPosition().getZ(), TOLERANCE);
    }

    @Test
    void aTranslationSeamLeavesTheHeadingAsSent() {
        Set<RelativeMovement> relatives = Set.of(RelativeMovement.X_ROT);

        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, relatives), context(TORUS));

        assertEquals(YAW, sent.getYRot());
        assertSame(relatives, sent.getRelativeArguments());
    }
}
