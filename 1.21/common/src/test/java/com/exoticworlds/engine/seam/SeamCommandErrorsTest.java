package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.OptionalDouble;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignSpan;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.flat.fold.ForeignFrameLoopFold;
import com.exoticworlds.shape.flat.fold.WorldLoopFold;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

class SeamCommandErrorsTest {
    private static final int MIN_BLOCK = -512;
    private static final int MAX_BLOCK = 511;
    private static final double FAR_OUTSIDE = 20481032.0;
    private static final int Y = 64;
    private static final String OUTSIDE_WORLD_KEY = "argument.exotic_worlds.pos.outside_world";
    private static final String OUTSIDE_FACES_KEY = "argument.exotic_worlds.pos.outside_faces";
    private static final String ACROSS_SEAM_KEY = "commands.exotic_worlds.region.across_seam";
    private static final String OVER_CORNER_KEY = "commands.exotic_worlds.region.over_corner";

    private static final int PLOT_RADIUS_CHUNKS = 64;
    private static final int FAR_OUTSIDE_CHUNK = (int) FAR_OUTSIDE / CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    private static final ForeignSpan PLOT_CHUNKS = new ForeignSpan(
            FAR_OUTSIDE_CHUNK - PLOT_RADIUS_CHUNKS, FAR_OUTSIDE_CHUNK + PLOT_RADIUS_CHUNKS);

    private static final int PLOT_BLOCK = FAR_OUTSIDE_CHUNK * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    private static final int WIDE_REGION = 1023;
    private static final int REGION_TOP = 63;

    private static final WorldFold TORUS = WorldFolds.of(
            ShapeFixtures.torus(ShapeFixtures.loopedBounds(-32, 32, -32, 32)));

    private static final WorldFold FRAMED = new ForeignFrameLoopFold(
            (WorldLoopFold) TORUS, List.of(new ForeignFrame(PLOT_CHUNKS, PLOT_CHUNKS)));

    private static final WorldFold X_ONLY = WorldFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE)));

    private static final CuboidAtlas ATLAS = CuboidAtlas.of(2, 3, 2, 0, 0);

    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(ATLAS);

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void refusesACoordinateOverTheBounds() {
        CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class,
                () -> requireX(TORUS, 600.5));

        assertArrayEquals(new Object[] {600L, MIN_BLOCK, MAX_BLOCK}, argsOf(refusal));
    }

    @Test
    void refusesACoordinateUnderTheBounds() {
        CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class,
                () -> requireZ(TORUS, -512.5));

        assertArrayEquals(new Object[] {-513L, MIN_BLOCK, MAX_BLOCK}, argsOf(refusal));
    }

    @Test
    void resolvesACoordinateInsideTheBounds() {
        assertDoesNotThrow(() -> {
            requireX(TORUS, MIN_BLOCK);
            requireX(TORUS, MAX_BLOCK + 0.9);
            requireZ(TORUS, 0.0);
            SeamCommandErrors.requireInsideWorld(TORUS, OptionalDouble.of(MAX_BLOCK + 0.9),
                    OptionalDouble.of(MIN_BLOCK));
        });
    }

    @Test
    void aSkewedWorldRefusesOnItsOwnRectangleOnBothAxes() {
        WorldFold skewed = WorldFolds.of(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-32, 32, -32, 32), 5));

        CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class, () -> requireX(skewed, 600.5));
        assertArrayEquals(new Object[] {600L, MIN_BLOCK, MAX_BLOCK}, argsOf(refusal));
        assertDoesNotThrow(() -> requireZ(skewed, MAX_BLOCK + 0.9));
    }

    @Test
    void refusesNothingOnAnUnboundedAxis() {
        assertDoesNotThrow(() -> requireZ(X_ONLY, FAR_OUTSIDE));
        assertDoesNotThrow(() -> requireX(WorldFolds.NOOP, FAR_OUTSIDE));
        assertThrows(CommandSyntaxException.class, () -> requireX(X_ONLY, FAR_OUTSIDE));
    }

    @Test
    void skipsARelativeCoordinate() {
        WorldCoordinate here = new WorldCoordinate(true, 0.0);
        assertDoesNotThrow(() -> SeamCommandErrors.requireInsideWorld(
                TORUS, new WorldCoordinate(true, FAR_OUTSIDE), here));
        assertThrows(CommandSyntaxException.class, () -> SeamCommandErrors.requireInsideWorld(
                TORUS, new WorldCoordinate(false, FAR_OUTSIDE), here));
    }

    @Test
    void aCuboidTakesAPointOnEveryFace() {
        for (CuboidFace face : ATLAS.faces()) {
            double x = face.minBlockX() + face.widthBlocks() / 2.0;
            double z = face.minBlockZ() + face.depthBlocks() / 2.0;
            assertDoesNotThrow(() -> SeamCommandErrors.requireInsideWorld(
                    CUBOID, OptionalDouble.of(x), OptionalDouble.of(z)), face.side().toString());
        }
    }

    @Test
    void aCuboidRefusesAPointInEveryEmptyCorner() {
        double[][] corners = {{16.5, 16.5}, {80.5, 16.5}, {112.5, 16.5}, {16.5, 96.5}, {100.5, 96.5}};
        for (double[] corner : corners) {
            CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class,
                    () -> SeamCommandErrors.requireInsideWorld(
                            CUBOID, OptionalDouble.of(corner[0]), OptionalDouble.of(corner[1])));
            assertEquals(OUTSIDE_FACES_KEY, keyOf(refusal));
            assertArrayEquals(new Object[] {(long) Math.floor(corner[0]), (long) Math.floor(corner[1])},
                    argsOf(refusal));
        }
    }

    @Test
    void aCuboidJudgesATypedAxisAloneByTheNetsExtent() {
        assertDoesNotThrow(() -> requireX(CUBOID, 16.5));
        assertDoesNotThrow(() -> requireZ(CUBOID, 16.5));

        CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class, () -> requireX(CUBOID, 200.5));
        assertEquals(OUTSIDE_WORLD_KEY, keyOf(refusal));
        assertArrayEquals(new Object[] {200L, 0, 127}, argsOf(refusal));
    }

    @Test
    void aCuboidRefusesARegionOverAnEmptyCorner() {
        CommandSyntaxException refusal = SeamCommandErrors.refusalForAmbiguousRegion(CUBOID, region(30, 30, 33, 33));

        assertNotNull(refusal);
        assertEquals(OVER_CORNER_KEY, keyOf(refusal));
    }

    @Test
    void aCuboidTakesARegionOnAFaceAndAcrossAnEdge() {
        assertNull(SeamCommandErrors.refusalForAmbiguousRegion(CUBOID, region(40, 40, 50, 50)));
        assertNull(SeamCommandErrors.refusalForAmbiguousRegion(CUBOID, region(60, 40, 70, 50)));
        assertNull(SeamCommandErrors.refusalForAmbiguousRegion(CUBOID, region(36, -4, 43, 3)));
    }

    @Test
    void aTorusRegionAcrossTheSeamKeepsItsOwnRefusal() {
        CommandSyntaxException refusal = SeamCommandErrors.refusalForAmbiguousRegion(
                TORUS, region(MIN_BLOCK, 0, MAX_BLOCK, 10));

        assertNotNull(refusal);
        assertEquals(ACROSS_SEAM_KEY, keyOf(refusal));
    }

    @Test
    void acceptsACoordinateInsideAForeignSpan() {
        assertDoesNotThrow(() -> {
            requireX(FRAMED, FAR_OUTSIDE);
            requireZ(FRAMED, FAR_OUTSIDE);
        });

        assertThrows(CommandSyntaxException.class, () -> requireX(TORUS, FAR_OUTSIDE));
        assertThrows(CommandSyntaxException.class, () -> requireZ(TORUS, FAR_OUTSIDE));
    }

    @Test
    void refusesACoordinateOutsideTheWorldAndEveryForeignSpan() {
        CommandSyntaxException refusal = assertThrows(CommandSyntaxException.class, () -> requireX(FRAMED, 600.5));

        assertArrayEquals(new Object[] {600L, MIN_BLOCK, MAX_BLOCK}, argsOf(refusal));
    }

    @Test
    void acceptsARegionInsideAForeignSpan() {
        BoundingBox plotRegion = new BoundingBox(
                PLOT_BLOCK, 0, PLOT_BLOCK, PLOT_BLOCK + WIDE_REGION, REGION_TOP, PLOT_BLOCK + WIDE_REGION);

        assertNull(SeamCommandErrors.refusalForAmbiguousRegion(FRAMED, plotRegion));
        assertDoesNotThrow(() -> SeamCommandErrors.requireUnambiguousRegion(FRAMED, plotRegion));

        assertNotNull(SeamCommandErrors.refusalForAmbiguousRegion(TORUS, plotRegion));
        assertThrows(CommandSyntaxException.class,
                () -> SeamCommandErrors.requireUnambiguousRegion(TORUS, plotRegion));
    }

    private static void requireX(WorldFold fold, double x) throws CommandSyntaxException {
        SeamCommandErrors.requireInsideWorld(fold, OptionalDouble.of(x), OptionalDouble.empty());
    }

    private static void requireZ(WorldFold fold, double z) throws CommandSyntaxException {
        SeamCommandErrors.requireInsideWorld(fold, OptionalDouble.empty(), OptionalDouble.of(z));
    }

    private static BoundingBox region(int minX, int minZ, int maxX, int maxZ) {
        return new BoundingBox(minX, Y, minZ, maxX, Y, maxZ);
    }

    private static String keyOf(CommandSyntaxException refusal) {
        return ((TranslatableContents) ((Component) refusal.getRawMessage()).getContents()).getKey();
    }

    private static Object[] argsOf(CommandSyntaxException refusal) {
        Component message = (Component) refusal.getRawMessage();
        return ((TranslatableContents) message.getContents()).getArgs();
    }
}
