package com.exoticworlds.compat.apprenticecodex.mixin;

import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import jp.aquafactory.apprenticecodex.capability.codexspelldata.spellstates.SearchBeaconState;
import jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;

@Mixin(targets = "jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService$AbstractPlacementSearchTask",
        remap = false)
public interface PlacementSearchTaskAccessor {
    @Accessor("origin")
    BlockPos exotic_worlds$getOrigin();

    @Accessor("structure")
    Structure exotic_worlds$getStructure();

    @Accessor("structureId")
    ResourceLocation exotic_worlds$getStructureId();

    @Accessor("state")
    SearchBeaconState exotic_worlds$getState();

    @Accessor("maxDistanceSq")
    double exotic_worlds$getMaxDistanceSq();

    @Accessor("processedStarts")
    Set<Long> exotic_worlds$getProcessedStarts();

    @Accessor("pendingResults")
    List<SearchBeaconSearchService.LocatedStructure> exotic_worlds$getPendingResults();
}
