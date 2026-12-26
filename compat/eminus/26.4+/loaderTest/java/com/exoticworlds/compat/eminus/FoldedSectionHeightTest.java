package com.exoticworlds.compat.eminus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.exoticworlds.compat.CompatFoldFixture;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.CrudeIncrementalIntIdentityHashBiMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.CachedChunkBiomeResolver;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.chunk.UpgradeData;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FoldedSectionHeightTest {
    private static final long SEED = 0x5EED_1234_ABCDL;
    private static final int BIOME_COUNT = 5;
    private static final int LAP_CHUNKS = 2 * CompatFoldFixture.WORLD_CHUNKS;
    private static final int LAP_QUARTS = 4 * LAP_CHUNKS;
    private static final int EDGE_CHUNK = -CompatFoldFixture.WORLD_CHUNKS;
    private static final HolderOwner<Biome> OWNER = new HolderOwner<>() {
    };
    private static final List<Holder<Biome>> HOLDERS = new ArrayList<>();
    private static final NoiseBiomeResolver LOOPED = (quartX, quartY, quartZ) -> HOLDERS.get(Math.floorMod(
            Math.floorMod(quartX, LAP_QUARTS) * 3 + quartY * 5 + Math.floorMod(quartZ, LAP_QUARTS) * 7, BIOME_COUNT));

    private static PalettedContainerFactory factory;

    @BeforeAll
    static void createContainers() {
        CrudeIncrementalIntIdentityHashBiMap<Holder<Biome>> ids = CrudeIncrementalIntIdentityHashBiMap.create(
                BIOME_COUNT);
        for (int biome = 0; biome < BIOME_COUNT; biome++) {
            Holder<Biome> holder = Holder.Reference.createStandAlone(OWNER,
                    ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace("biome_" + biome)));
            HOLDERS.add(holder);
            ids.add(holder);
        }

        factory = new PalettedContainerFactory(Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY),
                Blocks.AIR.defaultBlockState(), null, HOLDERS.getFirst(), Strategy.createForNoiseBiomes(ids), null,
                Strategy.createForBiomes(ids), null);
    }

    @Test
    void anEdgeChunkBakesTheSameBiomesOnEveryLap() {
        assertEquals(0, countDifferences(CompatFoldFixture.PER_AXIS));
    }

    @Test
    void withoutTheFoldTheLapsDisagree() {
        assertTrue(countDifferences(WorldFolds.NOOP) > 0);
    }

    private static int countDifferences(WorldFold fold) {
        PalettedContainer<Holder<Biome>> stored = bake(fold, EDGE_CHUNK);
        PalettedContainer<Holder<Biome>> twin = bake(fold, EDGE_CHUNK + LAP_CHUNKS);
        int differences = 0;
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    if (stored.get(x, y, z) != twin.get(x, y, z)) {
                        differences++;
                    }
                }
            }
        }

        return differences;
    }

    private static PalettedContainer<Holder<Biome>> bake(WorldFold fold, int chunkX) {
        LevelHeightAccessor height = new FoldedSectionHeight(LevelHeightAccessor.create(0, SectionPos.SECTION_SIZE),
                fold);
        ProtoChunk section = new ProtoChunk(new ChunkPos(chunkX, 0), UpgradeData.EMPTY, height, factory, null);
        return new CachedChunkBiomeResolver(section, LOOPED, SEED).fillSection(
                section.getSection(0).getBiomes(), SectionPos.sectionToBlockCoord(chunkX), 0, 0);
    }
}
