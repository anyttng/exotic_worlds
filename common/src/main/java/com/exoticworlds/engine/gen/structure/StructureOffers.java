package com.exoticworlds.engine.gen.structure;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.registry.RegistryReads;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

public final class StructureOffers {

    public static List<StructureSection> of(RegistryAccess registries, ChunkGenerator generator) {
        Set<Holder<Biome>> biomes = generator.getBiomeSource().possibleBiomes();
        return StructureCatalog.get().sectionsOf(setsOf(registries, generator)
                .filter(set -> set.value().placement() instanceof RandomSpreadStructurePlacement)
                .flatMap(set -> listedIn(set, biomes))
                .toList());
    }

    private static Stream<? extends Holder<StructureSet>> setsOf(RegistryAccess registries, ChunkGenerator generator) {
        if (generator instanceof FlatLevelSource flat && flat.settings().structureOverrides().isPresent()) {
            HolderSet<StructureSet> overrides = flat.settings().structureOverrides().get();
            return overrides.stream();
        }

        return RegistryReads.streamHolders(RegistryReads.getRegistry(registries, Registries.STRUCTURE_SET));
    }

    private static Stream<StructureCatalog.Listed> listedIn(Holder<StructureSet> set, Set<Holder<Biome>> biomes) {
        return set.unwrapKey().stream().flatMap(setKey -> set.value().structures().stream()
                .map(StructureSet.StructureSelectionEntry::structure)
                .filter(structure -> structure.value().biomes().stream().anyMatch(biomes::contains))
                .flatMap(structure -> structure.unwrapKey().stream())
                .map(structureKey -> new StructureCatalog.Listed(structureKey, setKey)));
    }

    private StructureOffers() {
    }
}
