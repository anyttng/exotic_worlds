package com.exoticworlds.shape.cuboid.seam;

import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.atlases;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.cuboidFold;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;

class EdgePassageTest {
    private static final int GLUED_EDGES = 7;

    @Test
    void aCuboidHasAPassagePerGluedEdge() {
        for (CuboidAtlas atlas : atlases()) {
            assertEquals(GLUED_EDGES, EdgePassages.of(cuboidFold(atlas)).getAll().size());
        }
    }

    @Test
    void aSampleLiesOffTheNetAndItsPairOnTheFaceAcrossTheEdge() {
        for (CuboidAtlas atlas : atlases()) {
            for (EdgePassage passage : EdgePassages.of(cuboidFold(atlas)).edges()) {
                for (SeamPoint sample : passage.samples()) {
                    SeamPoint away = passage.away(sample);
                    CuboidFace across = atlas.faceAt(away.x(), away.z());

                    assertNull(atlas.faceAt(sample.x(), sample.z()), sample + " past " + passage.edge());
                    assertNotNull(across, away + " across " + passage.edge());
                    assertEquals(passage.edge().second(), across.side());
                    assertEquals(sample.y(), away.y());
                }
            }
        }
    }

    @Test
    void eachSideIsReadFromAChunkOfItsOwnFace() {
        for (CuboidAtlas atlas : atlases()) {
            for (EdgePassage passage : EdgePassages.of(cuboidFold(atlas)).edges()) {
                for (SeamPoint sample : passage.samples()) {
                    assertEquals(passage.edge().first(), askingSide(atlas, passage, sample));
                    assertEquals(passage.edge().second(), askingSide(atlas, passage, passage.away(sample)));
                }
            }
        }
    }

    @Test
    void theLogLineCountsTheEdgesAndNamesEachBrokenOneOnce() {
        EdgePassages passages = EdgePassages.of(cuboidFold(atlases()[0]));
        EdgePassage first = passages.edges().getFirst();
        EdgePassage last = passages.edges().getLast();
        List<SeamPassage> broken = List.of(last, first, last);

        assertEquals("edges=7", passages.describe());
        assertEquals("edges=7 broken_edges=" + last.edge().first() + "-" + last.edge().second() + ","
                + first.edge().first() + "-" + first.edge().second(), passages.describeBroken(broken));
    }

    @Test
    void aBreakIsToldWithTheTwoFacesOfItsEdge() {
        EdgePassage topBack = EdgePassages.of(cuboidFold(atlases()[0])).edges().stream()
                .filter(passage -> passage.edge().first() == CuboidFace.Side.TOP
                        && passage.edge().second() == CuboidFace.Side.BACK)
                .findFirst()
                .orElseThrow();

        assertEquals(Component.translatable("commands.exotic_worlds.check_edge.broken.edge", "minecraft:overworld",
                "erosion", Component.translatable("commands.exotic_worlds.check_edge.face.top"),
                Component.translatable("commands.exotic_worlds.check_edge.face.back")),
                topBack.describeBreak("minecraft:overworld", "erosion"));
    }

    private static CuboidFace.Side askingSide(CuboidAtlas atlas, EdgePassage passage, SeamPoint at) {
        ChunkPos asking = passage.reading(at, () -> GenerationFoldContext.getContext().getAskingChunk());
        assertNotNull(asking);
        CuboidFace face = atlas.faceAt(asking.getMinBlockX(), asking.getMinBlockZ());
        assertNotNull(face, asking + " asks for " + at);
        return face.side();
    }
}
