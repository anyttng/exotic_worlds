package com.exoticworlds.compat.embersatlas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.phys.Vec3;

class WorldMapSeatTest {
    private static final WorldFold TINY = MapFolds.torus(-32, 32);
    private static final WorldFold LATTICE = MapFolds.latticeTorus(-32, 32, 8);
    private static final Vec3 PAST_EDGE = new Vec3(3072 + 500, 70, 0);

    @Test
    void repeatedCopiesKeepTheCameraOnTheCopyNearestThePlayer() {
        WorldMapSeat seat = new WorldMapSeat();

        assertEquals(new WorldMapSeat.Seated(3600, 0, 0, 0),
                seat.hold(TINY, MapCopies.REPEATED, PAST_EDGE, false, view(3600, 0)));
        assertEquals(new WorldMapSeat.Seated(3072, 0, -1024, 0),
                seat.hold(TINY, MapCopies.REPEATED, PAST_EDGE, false, view(4096, 0)));
    }

    @Test
    void oneCopyHoldsTheViewOnThePlayersLap() {
        WorldMapSeat seat = new WorldMapSeat();

        assertEquals(new WorldMapSeat.Seated(3072 + 412, 0, 0, 0),
                seat.hold(TINY, MapCopies.SINGLE, PAST_EDGE, true, view(PAST_EDGE.x, 0)));
        assertEquals(new WorldMapSeat.Seated(3072 + 412, 0, 0, 0),
                seat.hold(TINY, MapCopies.SINGLE, PAST_EDGE, false, view(3072 + 530, 0)),
                "a drag past the edge jumped to the other side");
    }

    @Test
    void oneCopyFollowsThePlayerIntoTheNextLapWithoutMovingThePicture() {
        WorldMapSeat seat = new WorldMapSeat();
        seat.hold(TINY, MapCopies.SINGLE, PAST_EDGE, false, view(3100, 0));

        assertEquals(new WorldMapSeat.Seated(4124, 0, 1024, 0),
                seat.hold(TINY, MapCopies.SINGLE, PAST_EDGE.add(1024, 0, 0), false, view(3100, 0)));
    }

    @Test
    void aTypedPlaceIsShownOnTheCopyOfThePlayer() {
        assertEquals(new Vec3(3172, 0, 0), WorldMapSeat.seat(TINY, MapCopies.SINGLE, PAST_EDGE, new Vec3(100, 0, 0)));
        assertEquals(new Vec3(4096 - 500, 0, 0),
                WorldMapSeat.seat(TINY, MapCopies.REPEATED, PAST_EDGE, new Vec3(-500, 0, 0)));
        assertEquals(new Vec3(100, 0, 0), WorldMapSeat.seat(TINY, MapCopies.REPEATED, null, new Vec3(1124, 0, 0)));
    }

    @Test
    void aSkewedLapMovesTheCameraOnBothAxes() {
        Vec3 inside = new Vec3(10, 0, 10);
        Vec3 lapped = LATTICE.nearestCopy(new Vec3(10, 0, 1034), inside);
        WorldMapSeat.Seated seated = new WorldMapSeat().hold(LATTICE, MapCopies.REPEATED, lapped, false,
                view(inside.x, inside.z));

        assertEquals(lapped, new Vec3(seated.x(), 0, seated.z()));
        assertEquals(1024, seated.lapZ());
    }

    private static WorldMapFrame view(double x, double z) {
        return new WorldMapFrame(x, z, 100, 80);
    }
}
