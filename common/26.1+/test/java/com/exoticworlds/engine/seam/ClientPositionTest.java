package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class ClientPositionTest {
    private static final int WIDTH_CHUNKS = 32;
    private static final double WIDTH_BLOCKS = 512.0;
    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS)));
    private static final WorldFold CYLINDER_X = WorldFolds.of(
            ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, WIDTH_CHUNKS)));
    private static final int SKEW_CHUNKS = 16;
    private static final double SKEW_BLOCKS = SKEW_CHUNKS * 16.0;
    private static final WorldFold SKEWED =
            WorldFolds.of(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS), SKEW_CHUNKS));
    private static final double MIRROR_X = 100.5;
    private static final double MIRROR_Z = -20.25;
    private static final String HALF_WORLD_WARNING = "Half-world step invariant violated";
    private static final double CAMERA_STEP_BLOCKS = 150.0;
    private static final int CAMERA_STEPS = 4;

    private final List<String> warnings = new ArrayList<>();
    private final CapturingAppender appender = new CapturingAppender(warnings);

    @BeforeEach
    void captureWarnings() {
        appender.start();
        logger().addAppender(appender);
    }

    @AfterEach
    void releaseWarnings() {
        logger().removeAppender(appender);
        appender.stop();
    }

    @Test
    void aClientAuthoredWriteAWholeLapAwayStaysOnTheClientsCopy() {
        ClientPosition mirror = seeded(TORUS);

        mirror.set(MIRROR_X + WIDTH_BLOCKS, MIRROR_Z, MirrorWriter.PLAYER_MOVE);
        mirror.set(MIRROR_X, MIRROR_Z - WIDTH_BLOCKS, MirrorWriter.VEHICLE_MOVE);

        assertEquals(MIRROR_X, mirror.getX());
        assertEquals(MIRROR_Z, mirror.getZ());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aClientAuthoredSetSeatsBothAxes() {
        ClientPosition mirror = seeded(TORUS);

        mirror.set(MIRROR_X - 2 * WIDTH_BLOCKS, MIRROR_Z + WIDTH_BLOCKS, MirrorWriter.PLAYER_MOVE);

        assertEquals(MIRROR_X, mirror.getX());
        assertEquals(MIRROR_Z, mirror.getZ());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aClientAuthoredWriteWithinHalfAWorldIsTakenAsIs() {
        ClientPosition mirror = seeded(TORUS);

        mirror.set(MIRROR_X + 200.0, MIRROR_Z, MirrorWriter.PLAYER_MOVE);
        assertEquals(MIRROR_X + 200.0, mirror.getX());

        mirror.set(MIRROR_X + 200.0 - 255.0, MIRROR_Z, MirrorWriter.PLAYER_MOVE);
        assertEquals(MIRROR_X + 200.0 - 255.0, mirror.getX());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aClientAuthoredWriteExactlyHalfAWorldAwayIsTakenAsIsAndDoesNotWarn() {
        ClientPosition mirror = seeded(TORUS);

        mirror.set(MIRROR_X + WIDTH_BLOCKS / 2, MIRROR_Z, MirrorWriter.PLAYER_MOVE);
        assertEquals(MIRROR_X + WIDTH_BLOCKS / 2, mirror.getX());

        mirror.set(MIRROR_X + WIDTH_BLOCKS / 2, MIRROR_Z - WIDTH_BLOCKS / 2, MirrorWriter.VEHICLE_MOVE);
        assertEquals(MIRROR_Z - WIDTH_BLOCKS / 2, mirror.getZ());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aServerAuthoredWriteALapAwayLandsRawAndWarns() {
        ClientPosition mirror = seeded(TORUS);

        mirror.set(MIRROR_X + WIDTH_BLOCKS, MIRROR_Z, MirrorWriter.POSITION_PACKET);

        assertEquals(MIRROR_X + WIDTH_BLOCKS, mirror.getX());
        assertEquals(MIRROR_Z, mirror.getZ());
        assertEquals(1, warnings.size(), warnings.toString());
        String warning = warnings.get(0);
        assertTrue(warning.startsWith(HALF_WORLD_WARNING), warning);
        assertTrue(warning.contains("by position_packet"), warning);
        assertTrue(warning.contains("mirror stepped from (100.5, -20.25) to (612.5, -20.25)"), warning);
    }

    @Test
    void onASkewedWorldAZLapWriteSeatsWithItsXShift() {
        ClientPosition mirror = seeded(SKEWED);

        mirror.set(MIRROR_X + SKEW_BLOCKS, MIRROR_Z + WIDTH_BLOCKS, MirrorWriter.PLAYER_MOVE);

        assertEquals(MIRROR_X, mirror.getX());
        assertEquals(MIRROR_Z, mirror.getZ());
        assertEquals(List.of(), warnings);
    }

    @Test
    void onASkewedWorldAStepAlongTheLatticeDoesNotWarnWherePerAxisHalvesWould() {
        ClientPosition mirror = seeded(SKEWED);

        mirror.set(MIRROR_X, MIRROR_Z + 270.0, MirrorWriter.POSITION_PACKET);

        assertEquals(MIRROR_Z + 270.0, mirror.getZ());
        assertEquals(List.of(), warnings);
    }

    @Test
    void theEndlessAxisOfACylinderTakesAnyStep() {
        ClientPosition mirror = seeded(CYLINDER_X);

        mirror.set(MIRROR_X, MIRROR_Z + WIDTH_BLOCKS, MirrorWriter.PLAYER_MOVE);
        assertEquals(MIRROR_Z + WIDTH_BLOCKS, mirror.getZ());

        mirror.set(MIRROR_X + WIDTH_BLOCKS, MIRROR_Z + WIDTH_BLOCKS, MirrorWriter.PLAYER_MOVE);
        assertEquals(MIRROR_X, mirror.getX());
        assertEquals(List.of(), warnings);
    }

    @Test
    void aCameraThatTravelsPastHalfALapKeepsTheCopyItSteppedTo() {
        ClientPosition mirror = seeded(TORUS);

        double cameraX = travel(mirror, CAMERA_STEPS);

        assertEquals(cameraX, mirror.anchor(0.0).x);
        assertEquals(MIRROR_Z, mirror.anchor(0.0).z);
        assertEquals(MIRROR_X, mirror.getX());
    }

    @Test
    void theAnchorIsTheMirrorAgainOnceTheCameraIsThePlayer() {
        ClientPosition mirror = seeded(TORUS);
        travel(mirror, CAMERA_STEPS);

        mirror.followCamera(null, Level.OVERWORLD);
        assertEquals(MIRROR_X, mirror.anchor(0.0).x);

        mirror.dropLeftCamera();
        assertEquals(MIRROR_X, mirror.destinationOf(TORUS, new Vec3(MIRROR_X, 0.0, MIRROR_Z), Set.of()).x);
    }

    @Test
    void leavingTheCameraSeatsTheTeleportOnTheCamerasCopyWithoutWarning() {
        ClientPosition mirror = seeded(TORUS);
        double cameraX = travel(mirror, CAMERA_STEPS);
        mirror.followCamera(null, Level.OVERWORLD);

        Vec3 destination = mirror.destinationOf(TORUS, TORUS.fold(new Vec3(cameraX, 0.0, MIRROR_Z)), Set.of());
        mirror.set(destination.x, destination.z, MirrorWriter.POSITION_PACKET);

        assertEquals(cameraX, destination.x);
        assertEquals(cameraX, mirror.getX());
        assertEquals(cameraX, mirror.anchor(0.0).x);
        assertEquals(List.of(), warnings);
    }

    @Test
    void aCameraInAnotherDimensionLeavesTheAnchorOnTheMirror() {
        ClientPosition mirror = seeded(TORUS);

        mirror.followCamera(new Vec3(MIRROR_X + CAMERA_STEP_BLOCKS, 0.0, MIRROR_Z), Level.NETHER);

        assertEquals(MIRROR_X, mirror.anchor(0.0).x);
    }

    @Test
    void anUnseededMirrorAcceptsAClientAuthoredWrite() {
        ClientPosition mirror = new ClientPosition();

        assertDoesNotThrow(() -> mirror.set(WIDTH_BLOCKS, 0.0, MirrorWriter.PLAYER_MOVE));
        assertEquals(List.of(), warnings);
    }

    private static double travel(ClientPosition mirror, int steps) {
        double cameraX = MIRROR_X;
        for (int step = 1; step <= steps; step++) {
            cameraX += CAMERA_STEP_BLOCKS;
            mirror.followCamera(TORUS.fold(new Vec3(cameraX, 0.0, MIRROR_Z)), Level.OVERWORLD);
        }

        return cameraX;
    }

    private static ClientPosition seeded(WorldFold fold) {
        ClientPosition mirror = new ClientPosition();
        mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, fold);
        return mirror;
    }

    private static org.apache.logging.log4j.core.Logger logger() {
        return ((LoggerContext) LogManager.getContext(false)).getLogger(ClientPosition.class.getName());
    }

    private static final class CapturingAppender extends AbstractAppender {
        private final List<String> warnings;

        CapturingAppender(List<String> warnings) {
            super("client-position-warnings", null, null, false, Property.EMPTY_ARRAY);
            this.warnings = warnings;
        }

        @Override
        public void append(LogEvent event) {
            if (event.getLoggerName().equals(ClientPosition.class.getName())
                    && event.getMessage().getFormattedMessage().startsWith(HALF_WORLD_WARNING)) {
                warnings.add(event.getMessage().getFormattedMessage());
            }
        }
    }
}
