package com.exoticworlds.engine.seam.circumnavigation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.mojang.serialization.Codec;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class SeamTravelBoxTest {
    private static final String AROUND_A = "around_a";
    private static final String AROUND_B = "around_b";
    private static final String AROUND_C = "around_c";
    private static final String OVERWORLD_KEY = "minecraft:overworld";
    private static final String LAP_X = "x";
    private static final String LAP_Z = "z";
    private static final CuboidAtlas ATLAS =
            CuboidAtlas.of(3, 5, 2, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);
    private static final WorldFold FOLD = CuboidFixtures.cuboidFold(ATLAS);
    private static final int LAP_AROUND_A_BLOCKS = 2 * (80 + 32);
    private static final int LAP_AROUND_B_BLOCKS = 2 * (48 + 32);
    private static final int LAP_AROUND_C_BLOCKS = 2 * (48 + 80);
    private static final double BLOCK_Y = CuboidFixtures.BLOCK_Y;
    private static final double CELL_CENTER = 0.5;
    private static final double VERTEX_RADIUS_BLOCKS = 8.0;
    private static final double VERTEX_ARC_STEP_DEGREES = 1.0;
    private static final double VERTEX_ARC_FIRST_DEGREES = -89.5;
    private static final double VERTEX_ARC_DEGREES = 270.0;
    private static final int VERTEX_LOOPS = 50;
    private static final int PARTIAL_BAND_BLOCKS = 20;
    private static final int NORTH_ONTO_TOP_BLOCKS = 45;
    private static final double TOLERANCE = 1.0E-9;
    private static final Vec3 EAST = new Vec3(1.0, 0.0, 0.0);
    private static final Vec3 WEST = new Vec3(-1.0, 0.0, 0.0);
    private static final Vec3 SOUTH = new Vec3(0.0, 0.0, 1.0);
    private static final Vec3 NORTH = new Vec3(0.0, 0.0, -1.0);

    private static final class Walker {
        private final SeamTravel travel = new SeamTravel();

        private Vec3 position;

        private Vec3 heading;

        Walker(Vec3 start, Vec3 heading) {
            this.position = start;
            this.heading = heading;
            this.travel.advance(FOLD, Level.OVERWORLD, start);
        }

        SeamTravel.Step step() {
            WorldFold.Folded<Vec3> next = FOLD.foldOriented(this.position.add(this.heading));
            this.heading = next.orientation().applyToDelta(this.heading);
            this.position = next.value();
            return this.travel.advance(FOLD, Level.OVERWORLD, this.position);
        }

        void turn(Vec3 heading) {
            this.heading = heading;
        }
    }

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    static Stream<Arguments> bands() {
        return Stream.of(
                Arguments.of(CuboidFace.Side.WEST, EAST, AROUND_B, LAP_AROUND_B_BLOCKS),
                Arguments.of(CuboidFace.Side.WEST, WEST, AROUND_B, LAP_AROUND_B_BLOCKS),
                Arguments.of(CuboidFace.Side.FRONT, SOUTH, AROUND_A, LAP_AROUND_A_BLOCKS),
                Arguments.of(CuboidFace.Side.FRONT, NORTH, AROUND_A, LAP_AROUND_A_BLOCKS),
                Arguments.of(CuboidFace.Side.WEST, SOUTH, AROUND_C, LAP_AROUND_C_BLOCKS),
                Arguments.of(CuboidFace.Side.WEST, NORTH, AROUND_C, LAP_AROUND_C_BLOCKS));
    }

    @ParameterizedTest
    @MethodSource("bands")
    void aStraightWalkAroundOneBandClosesOneLapOnItsLength(CuboidFace.Side start, Vec3 heading, String band,
            int lapBlocks) {
        Walker walker = new Walker(centerOf(start), heading);

        for (int block = 1; block < lapBlocks; block++) {
            assertFalse(walker.step().isLapClosed(), "closed after " + block + " of " + lapBlocks + " blocks");
        }

        SeamTravel.Step closing = walker.step();

        assertEquals(Set.of(band), closing.closed());
        assertEquals(0.0, walker.travel.getProgressIn(Level.OVERWORLD).getBlocks(band), TOLERANCE);
    }

    @Test
    void loopsAroundOneVertexCloseNoLap() {
        CuboidFace front = CuboidFixtures.face(ATLAS, CuboidFace.Side.FRONT);
        SeamTravel travel = new SeamTravel();
        int arcSteps = (int) (VERTEX_ARC_DEGREES / VERTEX_ARC_STEP_DEGREES);

        for (int loop = 0; loop < VERTEX_LOOPS; loop++) {
            for (int arcStep = 0; arcStep < arcSteps; arcStep++) {
                double radians = Math.toRadians(VERTEX_ARC_FIRST_DEGREES + arcStep * VERTEX_ARC_STEP_DEGREES);
                Vec3 position = new Vec3(
                        front.minBlockX() + VERTEX_RADIUS_BLOCKS * Math.cos(radians),
                        BLOCK_Y,
                        front.minBlockZ() + VERTEX_RADIUS_BLOCKS * Math.sin(radians));
                assertFalse(travel.advance(FOLD, Level.OVERWORLD, position).isLapClosed(),
                        "closed on loop " + loop + " at " + position);
            }
        }
    }

    @Test
    void steppingOntoABandsCapStartsItsLapOver() {
        Walker walker = new Walker(centerOf(CuboidFace.Side.WEST), EAST);
        for (int block = 0; block < PARTIAL_BAND_BLOCKS; block++) {
            walker.step();
        }
        double beforeCap = walker.travel.getProgressIn(Level.OVERWORLD).getBlocks(AROUND_B);

        walker.turn(NORTH);
        for (int block = 0; block < NORTH_ONTO_TOP_BLOCKS; block++) {
            walker.step();
        }
        walker.turn(SOUTH);
        for (int block = 0; block < NORTH_ONTO_TOP_BLOCKS; block++) {
            walker.step();
        }

        assertEquals(PARTIAL_BAND_BLOCKS, beforeCap, TOLERANCE);
        assertEquals(0.0, walker.travel.getProgressIn(Level.OVERWORLD).getBlocks(AROUND_B), TOLERANCE);
    }

    @Test
    void theCodecCarriesABoxLedgerBesideATorusOne() {
        Walker walker = new Walker(centerOf(CuboidFace.Side.FRONT), SOUTH);
        for (int block = 0; block < PARTIAL_BAND_BLOCKS; block++) {
            walker.step();
        }
        WorldFold torus = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(32)));
        walker.travel.advance(torus, Level.NETHER, new Vec3(0.0, BLOCK_Y, 0.0));
        walker.travel.advance(torus, Level.NETHER, new Vec3(40.0, BLOCK_Y, 0.0));

        Codec<SeamTravel> codec = SeamTravel.CODEC;
        Tag encoded = codec.encodeStart(NbtOps.INSTANCE, walker.travel).getOrThrow();
        SeamTravel decoded = codec.parse(NbtOps.INSTANCE, encoded).getOrThrow();

        assertEquals(-PARTIAL_BAND_BLOCKS, decoded.getProgressIn(Level.OVERWORLD).getBlocks(AROUND_A), TOLERANCE);
        assertEquals(40.0, decoded.getProgressIn(Level.NETHER).getBlocks(LAP_X), TOLERANCE);
    }

    static Stream<Arguments> storedLaps() {
        return Stream.of(
                Arguments.of(WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(32))),
                        Map.of(LAP_X, 1.0, LAP_Z, 0.0)),
                Arguments.of(WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 32))),
                        Map.of(LAP_X, 1.0, LAP_Z, 0.0)),
                Arguments.of(FOLD, Map.of(AROUND_A, 0.0, AROUND_B, 1.0, AROUND_C, 0.0)));
    }

    @ParameterizedTest
    @MethodSource("storedLaps")
    void everyShapeStoresItsLapsUnderTheKeysOfOlderSaves(WorldFold fold, Map<String, Double> laps) {
        SeamTravel travel = new SeamTravel();
        Vec3 start = centerOf(CuboidFace.Side.FRONT);
        travel.advance(fold, Level.OVERWORLD, start);
        travel.advance(fold, Level.OVERWORLD, start.add(EAST));

        CompoundTag stored = new CompoundTag();
        laps.forEach(stored::putDouble);
        CompoundTag expected = new CompoundTag();
        expected.put(OVERWORLD_KEY, stored);

        assertEquals(expected, SeamTravel.CODEC.encodeStart(NbtOps.INSTANCE, travel).getOrThrow());
    }

    private static Vec3 centerOf(CuboidFace.Side side) {
        CuboidFace face = CuboidFixtures.face(ATLAS, side);
        return new Vec3(
                face.minBlockX() + face.widthBlocks() / 2 + CELL_CENTER,
                BLOCK_Y,
                face.minBlockZ() + face.depthBlocks() / 2 + CELL_CENTER);
    }
}
