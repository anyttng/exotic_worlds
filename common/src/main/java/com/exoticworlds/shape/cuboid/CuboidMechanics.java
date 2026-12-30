package com.exoticworlds.shape.cuboid;

import java.util.Optional;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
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
import com.exoticworlds.shape.cuboid.border.CuboidBorder;
import com.exoticworlds.shape.cuboid.noise.CuboidCellGrid;
import com.exoticworlds.shape.cuboid.noise.CuboidNoise;
import com.exoticworlds.shape.cuboid.noise.CuboidScaleSpan;
import com.exoticworlds.shape.cuboid.seam.BandLapMeter;
import com.exoticworlds.shape.cuboid.seam.CuboidArrivalMapper;
import com.exoticworlds.shape.cuboid.seam.CuboidSpawnSurface;
import com.exoticworlds.shape.cuboid.seam.CuboidSpreadArea;
import com.exoticworlds.shape.cuboid.seam.EdgePassages;
import com.exoticworlds.shape.cuboid.seam.FaceCornerRefusals;
import com.exoticworlds.shape.cuboid.structure.CuboidRingPlacement;
import com.exoticworlds.shape.cuboid.structure.SplitSectorCells;

import net.minecraft.world.level.ChunkPos;

public record CuboidMechanics(CuboidFold fold, ShapeNoise noise, LapMeter lapMeter, ArrivalMapper arrivalMapper)
        implements ShapeMechanics {
    public CuboidMechanics(CuboidFold fold) {
        this(fold, new CuboidNoise(fold), new BandLapMeter(fold), new CuboidArrivalMapper());
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }

    @Override
    public Optional<NoiseScaleSpan> getNoiseScaleSpan() {
        return Optional.of(CuboidScaleSpan.of(this.fold.getCuboidAtlas()));
    }

    @Override
    public AquiferCellGrid createAquiferCellGrid(int vanillaCellWidthBlocks) {
        return CuboidCellGrid.of(this.fold.getCuboidAtlas(), vanillaCellWidthBlocks);
    }

    @Override
    public SectorCells createSectorCells(int spacingChunks, ChunkPos center) {
        return new SplitSectorCells(this.fold, spacingChunks, center);
    }

    @Override
    public RingPlacement getRingPlacement() {
        return new CuboidRingPlacement(this.fold);
    }

    @Override
    public SpawnSurface getSpawnSurface() {
        return new CuboidSpawnSurface(this.fold);
    }

    @Override
    public SeamBorder createBorder(double minX, double maxX, double minZ, double maxZ) {
        return new CuboidBorder(this.fold, minX, maxX, minZ, maxZ);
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
        return EdgePassages.of(this.fold);
    }

    @Override
    public CommandRefusals getCommandRefusals() {
        return new FaceCornerRefusals(this.fold);
    }

    @Override
    public Optional<SpreadArea> createSpreadArea(SpreadArea.Bounds area) {
        return CuboidSpreadArea.of(this.fold, area);
    }
}
