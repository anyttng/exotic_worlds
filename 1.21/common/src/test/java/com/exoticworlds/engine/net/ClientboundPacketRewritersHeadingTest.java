package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class ClientboundPacketRewritersHeadingTest {
    private static final double TOLERANCE = 1.0e-6;
    private static final int VIEW_DISTANCE_CHUNKS = 5;
    private static final int TORUS_WIDTH_IN_CHUNKS = 32;
    private static final int TELEPORT_ID = 3;

    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(TORUS_WIDTH_IN_CHUNKS)));

    private static final double ANCHOR_X = 60.0;
    private static final Vec3 DESTINATION = new Vec3(58.5, 70.0, 2.5);
    private static final Vec3 BESIDE_THE_MIRROR = new Vec3(-1.5, 70.0, 2.5);
    private static final Vec3 STEP = new Vec3(3.0, 1.0, 0.0);
    private static final float YAW = 30.0F;
    private static final float PITCH = 12.0F;

    private static TranslationContext context(WorldFold fold, ClientPosition clientPosition) {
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
                }, false);
    }

    private static TranslationContext context(WalkedMirrors.Walked walked) {
        return context(walked.fold(), walked.mirror());
    }

    private static Vec3 besideTheMirror(WalkedMirrors.Walked walked) {
        return walked.serverPoint().add(BESIDE_THE_MIRROR);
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
        WalkedMirrors.Walked walked = WalkedMirrors.acrossAQuarterTurn();
        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(besideTheMirror(walked), Set.of()), context(walked));

        assertEquals(YAW + 90.0F, sent.getYRot());
        assertEquals(PITCH, sent.getXRot());
        assertEquals(Set.of(), sent.getRelativeArguments());
    }

    @Test
    void aTeleportToAMirroredCopyCarriesTheHeadingReflected() {
        WalkedMirrors.Walked walked = WalkedMirrors.acrossAMirror();
        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(besideTheMirror(walked), Set.of()), context(walked));

        assertEquals(-YAW, sent.getYRot());
    }

    @Test
    void aRelativeTurnIsReversedOnlyByAMirror() {
        Set<RelativeMovement> relatives = Set.of(RelativeMovement.Y_ROT);
        WalkedMirrors.Walked quarterTurn = WalkedMirrors.acrossAQuarterTurn();
        WalkedMirrors.Walked mirror = WalkedMirrors.acrossAMirror();

        ClientboundPlayerPositionPacket turned = ClientboundPacketRewriters.playerPosition(
                teleport(besideTheMirror(quarterTurn), relatives), context(quarterTurn));
        ClientboundPlayerPositionPacket mirrored = ClientboundPacketRewriters.playerPosition(
                teleport(besideTheMirror(mirror), relatives), context(mirror));

        assertEquals(YAW, turned.getYRot());
        assertEquals(-YAW, mirrored.getYRot());
    }

    @Test
    void aRelativeStepOnAQuarterTurnCopyIsTakenAlongTheTurnedAxis() {
        WalkedMirrors.Walked walked = WalkedMirrors.acrossAQuarterTurn();
        Vec3 before = walked.clientPoint();
        TranslationContext context = context(walked);

        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(STEP, Set.of(RelativeMovement.X, RelativeMovement.Y, RelativeMovement.Z)), context);

        assertClose(new Vec3(0.0, STEP.y, STEP.x), new Vec3(sent.getX(), sent.getY(), sent.getZ()), "the step");
        assertEquals(before.x, context.clientPosition().getX(), TOLERANCE);
        assertEquals(before.z + STEP.x, context.clientPosition().getZ(), TOLERANCE);
    }

    @Test
    void aTranslationSeamLeavesTheHeadingAsSent() {
        Set<RelativeMovement> relatives = Set.of(RelativeMovement.X_ROT);

        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(ANCHOR_X, 0.0, Level.OVERWORLD, null, TORUS);

        ClientboundPlayerPositionPacket sent = ClientboundPacketRewriters.playerPosition(
                teleport(DESTINATION, relatives), context(TORUS, clientPosition));

        assertEquals(YAW, sent.getYRot());
        assertSame(relatives, sent.getRelativeArguments());
    }
}
