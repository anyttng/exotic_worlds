package com.exoticworlds.engine.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

class CountedNeighborsTest {
    private static final int MAX_NEIGHBORS = 26;
    private static final int SECTION_Y = 4;
    private static final List<CuboidFold> CUBOIDS = List.of(
            CuboidFixtures.cuboidFold(new CuboidShape(16, 16, 16).atlas()),
            CuboidFixtures.cuboidFold(new CuboidShape(16, 24, 40).atlas()));

    private static List<Long> netChunks(CuboidFold fold) {
        List<Long> chunks = new ArrayList<>();
        for (CuboidFace face : fold.getAtlas().faces()) {
            int minChunkX = SectionPos.blockToSectionCoord(face.minBlockX());
            int minChunkZ = SectionPos.blockToSectionCoord(face.minBlockZ());
            int widthChunks = SectionPos.blockToSectionCoord(face.widthBlocks());
            int depthChunks = SectionPos.blockToSectionCoord(face.depthBlocks());
            for (int x = minChunkX; x < minChunkX + widthChunks; x++) {
                for (int z = minChunkZ; z < minChunkZ + depthChunks; z++) {
                    chunks.add(ChunkPos.asLong(x, z));
                }
            }
        }

        return chunks;
    }

    private static List<Long> countedNeighbors(WorldFold fold, long sectionNode) {
        CountedNeighbors counted = new CountedNeighbors();
        List<Long> neighbors = new ArrayList<>();
        for (int offsetX = -1; offsetX <= 1; offsetX++) {
            for (int offsetY = -1; offsetY <= 1; offsetY++) {
                for (int offsetZ = -1; offsetZ <= 1; offsetZ++) {
                    if (offsetX == 0 && offsetY == 0 && offsetZ == 0) {
                        continue;
                    }

                    long neighbor = fold.foldSectionNodeFrom(sectionNode,
                            SectionPos.offset(sectionNode, offsetX, offsetY, offsetZ));
                    if (counted.tryCount(neighbor)) {
                        neighbors.add(neighbor);
                    }
                }
            }
        }

        return neighbors;
    }

    @Test
    void everySectionOfAFilledNetIsCountedOnceByEachNeighborAndAtMostTwentySixTimes() {
        for (CuboidFold fold : CUBOIDS) {
            Map<Long, Integer> counts = new HashMap<>();
            Map<Long, Set<Long>> namers = new HashMap<>();
            for (long chunk : netChunks(fold)) {
                for (int y = SECTION_Y - 1; y <= SECTION_Y + 1; y++) {
                    long source = SectionPos.asLong(ChunkPos.getX(chunk), y, ChunkPos.getZ(chunk));
                    for (long neighbor : countedNeighbors(fold, source)) {
                        counts.merge(neighbor, 1, Integer::sum);
                        namers.computeIfAbsent(neighbor, key -> new HashSet<>()).add(source);
                    }
                }
            }

            for (long chunk : netChunks(fold)) {
                long section = SectionPos.asLong(ChunkPos.getX(chunk), SECTION_Y, ChunkPos.getZ(chunk));
                int count = counts.getOrDefault(section, 0);
                String where = SectionPos.of(section) + " on " + fold.getAtlas();

                assertTrue(count <= MAX_NEIGHBORS, where + " counted " + count);
                assertEquals(namers.get(section).size(), count, where);
            }
        }
    }

    @Test
    void everyCountedNeighborOfANetSectionIsOnTheNetAndNotTheSectionItself() {
        for (CuboidFold fold : CUBOIDS) {
            for (long chunk : netChunks(fold)) {
                long section = SectionPos.asLong(ChunkPos.getX(chunk), SECTION_Y, ChunkPos.getZ(chunk));
                for (long neighbor : countedNeighbors(fold, section)) {
                    String where = SectionPos.of(neighbor) + " beside " + SectionPos.of(section);

                    assertFalse(fold.isOver(new ChunkPos(SectionPos.x(neighbor), SectionPos.z(neighbor))), where);
                    assertTrue(neighbor != section, where);
                }
            }
        }
    }
}
