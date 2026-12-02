package com.exoticworlds.compat.apprenticecodex.mixin;

import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import jp.aquafactory.apprenticecodex.capability.codexspelldata.spellstates.SearchBeaconState;
import jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

@Mixin(value = SearchBeaconSearchService.class, remap = false)
public interface SearchBeaconSearchServiceInvoker {
    @Invoker("tryResolveLocatedStructure")
    static SearchBeaconSearchService.@Nullable LocatedStructure exotic_worlds$tryResolveLocatedStructure(
            ServerLevel level, BlockPos origin, Structure structure, StructurePlacement placement,
            ResourceLocation structureId, SearchBeaconState state, ChunkPos candidateChunk, double maxDistanceSq,
            Set<Long> processedStarts) {
        throw new AssertionError();
    }
}
