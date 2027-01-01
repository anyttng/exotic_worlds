package com.exoticworlds.compat.embersatlas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

class LandPassTest {
    private static final float EXACT = 1.0E-4F;
    private static final WorldFold TINY = MapFolds.torus(-32, 32);
    private static final WorldFold LATTICE = MapFolds.latticeTorus(-32, 32, 8);
    private static final WorldFold OFF_GRID = MapFolds.torus(-937, 938);
    private static final WorldFold CYLINDER = MapFolds.cylinder(-32, 32);

    @Test
    void aWindowOfManyCopiesIsDrawnInOnePass() {
        for (WorldFold fold : List.of(TINY, LATTICE)) {
            List<LandPass> passes = passes(fold, new WorldMapFrame(300, -200, 8000, 5000));

            assertEquals(1, passes.size());
            assertEquals(-512, passes.get(0).getMinX());
            assertEquals(512, passes.get(0).getMaxZ());
            assertTrue(passes.get(0).getCopies().size() > 100, "copies: " + passes.get(0).getCopies().size());
        }
    }

    @Test
    void aWindowOnTheCornerOfABigWorldLoadsTheLandItShowsAlone() {
        List<LandPass> passes = passes(OFF_GRID, new WorldMapFrame(15008, 15008, 300, 200));

        assertEquals(4, passes.size());
        int blocks = passes.stream().mapToInt(pass -> (pass.getMaxX() - pass.getMinX()) * (pass.getMaxZ() - pass.getMinZ())).sum();
        assertEquals(600 * 400, blocks);
    }

    @Test
    void aCylinderRepeatsAlongItsLoopAlone() {
        LandPass pass = passes(CYLINDER, new WorldMapFrame(0, 4000, 3000, 1000)).get(0);

        assertEquals(List.of(3000, 5000), List.of(pass.getMinZ(), pass.getMaxZ()));
        assertTrue(pass.getCopies().stream().allMatch(copy -> copy.dz() == 0), pass.getCopies().toString());
    }

    @Test
    void oneCopyIsShownWhereTheCameraStands() {
        WorldMapFrame view = new WorldMapFrame(1024 * 3 + 10, 0, 480, 270);

        assertEquals(List.of(new WorldCopies.Copy(3072, 0)), view.getCopies(TINY, MapCopies.SINGLE));
        assertEquals(1, view.widened(400).getCopies(TINY, MapCopies.SINGLE).size());
    }

    @Test
    void theRegionsOfAPassEndAtTheEdge() {
        LandPass pass = passes(TINY, new WorldMapFrame(0, 0, 5000, 5000)).get(0);

        assertTrue(pass.isTouchingRegion(0, -1, 0));
        assertFalse(pass.isTouchingRegion(1, 0, 0));
        assertEquals(0, EmbersAtlasFold.regionOfBlock((int) Math.floor(pass.getCenterX() + pass.getHalfWidth())));
        assertEquals(-1, EmbersAtlasFold.regionOfBlock((int) Math.floor(pass.getCenterX() - pass.getHalfWidth())));
    }

    @Test
    void drawingStartsAtTheLandNearestTheCamera() {
        LandPass pastEdge = passes(OFF_GRID, new WorldMapFrame(15000, 0, 300, 200)).stream()
                .filter(pass -> pass.getMinX() == -14992).findFirst().orElseThrow();

        assertEquals(-14992, pastEdge.focusNear(15000, 0).x());
    }

    @Test
    void aTileWiderThanTheWorldIsCutAtItsEdge() {
        WorldMapFrame view = new WorldMapFrame(15000, 0, 300, 200);
        LandPass pastEdge = passes(OFF_GRID, view).stream().filter(pass -> pass.getMinX() == -14992).findFirst()
                .orElseThrow();
        float left = (float) (-16384 - pastEdge.getCenterX());
        float top = (float) (-16384 - pastEdge.getCenterZ());
        LandQuad quad = new DrawnLand(pastEdge, view, false, true).quad(left, top, 32768, 0.0F, 0.0F, 1.0F);

        assertEquals(15008 - 15000, quad.cornerX(left), EXACT);
        assertEquals(300, quad.cornerX(left + 32768), 1.0F);
        assertEquals((16384 - 14992) / 32768.0F, quad.textureU(0.0F), EXACT);
        assertEquals((16384 - 14992 + 292) / 32768.0F, quad.textureU(1.0F), EXACT);
    }

    @Test
    void aTileInsideTheWorldKeepsItsTexture() {
        WorldMapFrame view = new WorldMapFrame(0, 0, 5000, 5000);
        LandPass pass = passes(TINY, view).get(0);
        LandQuad quad = new DrawnLand(pass, view, true, true).quad(0.0F, -512.0F, 512, 0.25F, 0.5F, 0.25F);

        assertEquals(0.25F, quad.textureU(0.25F));
        assertEquals(0.5F, quad.textureU(0.5F));
        assertEquals(0.5F, quad.textureV(0.5F));
        assertEquals(0.75F, quad.textureV(0.75F));
    }

    private static List<LandPass> passes(WorldFold fold, WorldMapFrame view) {
        return LandPass.of(view.getPieces(fold, MapCopies.REPEATED));
    }
}
