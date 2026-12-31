package com.exoticworlds.compat.mapstitch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.mapstitch.WorldMapView.Span;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

class WorldMapViewTest {
    private static final int MAP_BLOCKS = 128;
    private static final int SCREEN_WIDTH = 480;
    private static final int SCREEN_HEIGHT = 270;

    private static final WorldFold TINY = MapFolds.torus(-16, 16);
    private static final WorldFold UNEVEN = MapFolds.torus(-937, 938);
    private static final WorldFold SKEWED = MapFolds.latticeTorus(-16, 16, 8);

    @Test
    void repeatedMarkerStandsOnTheCopyNearestTheCamera() {
        assertEquals(new Vec3(762.0, 0.0, 10.0), repeated(TINY).seat(new Vec3(700.0, 0.0, 0.0), 250.0, 10.0));
        assertEquals(new Vec3(250.0, 0.0, 10.0), single(TINY).seat(new Vec3(700.0, 0.0, 0.0), 762.0, 10.0));
    }

    @Test
    void skewedMarkerMovesOnBothAxesTogether() {
        Vec3 camera = new Vec3(0.0, 0.0, 512.0);
        Vec3 seated = repeated(SKEWED).seat(camera, 0.0, 0.0);

        assertEquals(512.0, seated.z);
        assertEquals(128.0, Math.abs(seated.x));
        assertEquals(new Vec3(0.0, 0.0, 0.0), repeated(SKEWED).canonical(seated.x, seated.z));
    }

    @Test
    void cylinderKeepsItsOpenAxis() {
        assertEquals(new Vec3(-12.0, 0.0, 9000.0),
                repeated(MapFolds.cylinder(-16, 16)).canonical(500.0, 9000.0));
    }

    @Test
    void repeatedZoomKeepsTheWorldAtLeast64PixelsWide() {
        WorldMapView view = repeated(TINY);

        assertEquals(-2, view.zoomLevelFloor(0, SCREEN_WIDTH, SCREEN_HEIGHT));
        assertEquals(-1, view.zoomLevelFloor(2, SCREEN_WIDTH, SCREEN_HEIGHT));
        assertEquals(1, view.zoomLevelFloor(4, SCREEN_WIDTH, SCREEN_HEIGHT));
        assertEquals(-2, new WorldMapView(null, MapCopies.REPEATED).zoomLevelFloor(4, SCREEN_WIDTH, SCREEN_HEIGHT));
    }

    @Test
    void singleZoomCoversTheScreenUpToTheClosestZoom() {
        assertEquals(0, single(TINY).zoomLevelFloor(0, SCREEN_WIDTH, SCREEN_HEIGHT));
        assertEquals(1, single(TINY).zoomLevelFloor(4, SCREEN_WIDTH, SCREEN_HEIGHT));
    }

    @Test
    void singleViewIsHeldInsideAndASmallWorldIsCentered() {
        assertEquals(new Vec3(56.0, 0.0, -156.0), single(TINY).held(new Vec3(250.0, 0.0, -400.0), 200.0, 100.0));
        assertEquals(new Vec3(0.0, 0.0, 0.0), single(TINY).held(new Vec3(250.0, 0.0, -400.0), 300.0, 300.0));
        assertEquals(new Vec3(250.0, 0.0, -400.0), repeated(TINY).held(new Vec3(250.0, 0.0, -400.0), 200.0, 100.0));
    }

    @Test
    void copiesKeepTheExactWidthOfAWorldOffTheMapGrid() {
        List<WorldCopies.Copy> copies = repeated(UNEVEN).copies(new Vec3(15000.0, 0.0, 0.0), 240.0, 135.0, MAP_BLOCKS);

        assertEquals(Set.of(new WorldCopies.Copy(0, 0), new WorldCopies.Copy(30000, 0)), Set.copyOf(copies));
    }

    @Test
    void singleShowsAMapAcrossTheEdgeInTwoParts() {
        WorldMapView view = single(TINY);

        assertEquals(new Span(0, 64), view.tilePixels(Direction.Axis.X, 192, MAP_BLOCKS));
        assertEquals(new Span(64, 128), view.tilePixels(Direction.Axis.X, 192 - 512, MAP_BLOCKS));
        assertEquals(new Span(0, 128), view.tilePixels(Direction.Axis.X, 64, MAP_BLOCKS));
        assertEquals(new Span(128, 128), view.tilePixels(Direction.Axis.X, -448, MAP_BLOCKS));
        assertEquals(new Span(0, 128), repeated(TINY).tilePixels(Direction.Axis.X, 192, MAP_BLOCKS));
    }

    private static WorldMapView repeated(WorldFold fold) {
        return new WorldMapView(fold, MapCopies.REPEATED);
    }

    private static WorldMapView single(WorldFold fold) {
        return new WorldMapView(fold, MapCopies.SINGLE);
    }
}
