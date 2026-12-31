package com.exoticworlds.shape.flat;

import java.util.Optional;

import com.exoticworlds.engine.fold.SeamBorder;
import com.exoticworlds.engine.gen.structure.SectorCells;
import com.exoticworlds.engine.mechanics.ArrivalMapper;
import com.exoticworlds.engine.mechanics.CommandRefusals;
import com.exoticworlds.engine.mechanics.LapMeter;
import com.exoticworlds.engine.mechanics.NoiseScaleSpan;
import com.exoticworlds.engine.mechanics.RingPlacement;
import com.exoticworlds.engine.mechanics.SeamPassages;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.mechanics.SpawnSurface;
import com.exoticworlds.engine.noise.AquiferCellGrid;
import com.exoticworlds.engine.seam.SpreadArea;
import com.exoticworlds.shape.flat.border.LatticeBorder;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.noise.FlatNoise;
import com.exoticworlds.shape.flat.noise.LapScaleSpan;
import com.exoticworlds.shape.flat.noise.TilingCellGrid;
import com.exoticworlds.shape.flat.seam.LapPassages;
import com.exoticworlds.shape.flat.seam.LatticeArrivalMapper;
import com.exoticworlds.shape.flat.seam.LatticeLapMeter;
import com.exoticworlds.shape.flat.seam.LatticeSpreadArea;
import com.exoticworlds.shape.flat.seam.UnfoldedSpawnSurface;
import com.exoticworlds.shape.flat.structure.LatticeRingPlacement;
import com.exoticworlds.shape.flat.structure.LatticeSectorCells;

import net.minecraft.world.level.ChunkPos;

public record FlatMechanics(PeriodicFold fold, ShapeNoise noise, LapMeter lapMeter, ArrivalMapper arrivalMapper)
        implements ShapeMechanics {
    public FlatMechanics(PeriodicFold fold) {
        this(fold, new FlatNoise(fold), new LatticeLapMeter(fold), new LatticeArrivalMapper(fold));
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }

    @Override
    public Optional<NoiseScaleSpan> getNoiseScaleSpan() {
        return LapScaleSpan.of(this.fold);
    }

    @Override
    public AquiferCellGrid createAquiferCellGrid(int vanillaCellWidthBlocks) {
        return TilingCellGrid.of(this.fold.getBlockLattice(), vanillaCellWidthBlocks);
    }

    @Override
    public SectorCells createSectorCells(int spacingChunks, ChunkPos center) {
        return new LatticeSectorCells(this.fold.getChunkLattice(), spacingChunks, center);
    }

    @Override
    public RingPlacement getRingPlacement() {
        return new LatticeRingPlacement(this.fold);
    }

    @Override
    public SpawnSurface getSpawnSurface() {
        return new UnfoldedSpawnSurface();
    }

    @Override
    public SeamBorder createBorder(double minX, double maxX, double minZ, double maxZ) {
        return new LatticeBorder(this.fold.getBlockLattice(), minX, maxX, minZ, maxZ);
    }

    @Override
    public LapMeter getLapMeter() {
        return this.lapMeter;
    }

    @Override
    public ArrivalMapper getArrivalMapper() {
        return this.arrivalMapper;
    }

    @Override
    public SeamPassages createSeamPassages() {
        return LapPassages.of(this.fold.getBlockLattice());
    }

    @Override
    public CommandRefusals getCommandRefusals() {
        return CommandRefusals.NONE;
    }

    @Override
    public Optional<SpreadArea> createSpreadArea(SpreadArea.Bounds area) {
        return LatticeSpreadArea.of(this.fold, area);
    }
}
