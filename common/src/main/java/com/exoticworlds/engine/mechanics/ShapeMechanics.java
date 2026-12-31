package com.exoticworlds.engine.mechanics;

import java.util.Optional;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.SeamBorder;
import com.exoticworlds.engine.gen.structure.SectorCells;
import com.exoticworlds.engine.noise.AquiferCellGrid;
import com.exoticworlds.engine.seam.SpreadArea;

import net.minecraft.world.level.ChunkPos;

public interface ShapeMechanics {
    static ShapeMechanics of(WorldFold fold) {
        return fold.getSlot().getOrCreate(ShapeMechanics.class, fold, ShapeMechanicsRegistry::create);
    }

    ShapeNoise getNoise();

    Optional<NoiseScaleSpan> getNoiseScaleSpan();

    AquiferCellGrid createAquiferCellGrid(int vanillaCellWidthBlocks);

    SectorCells createSectorCells(int spacingChunks, ChunkPos center);

    RingPlacement getRingPlacement();

    SpawnSurface getSpawnSurface();

    LapMeter getLapMeter();

    ArrivalMapper getArrivalMapper();

    SeamPassages createSeamPassages();

    CommandRefusals getCommandRefusals();

    Optional<SpreadArea> createSpreadArea(SpreadArea.Bounds area);

    SeamBorder createBorder(double minX, double maxX, double minZ, double maxZ);
}
