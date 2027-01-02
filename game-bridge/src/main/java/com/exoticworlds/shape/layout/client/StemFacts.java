package com.exoticworlds.shape.layout.client;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeDerivations;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.shape.layout.DimensionLayout;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;

public record StemFacts(Map<ResourceKey<LevelStem>, Double> coordinateScales,
        Set<ResourceKey<LevelStem>> endTerrainStems,
        Map<ResourceKey<LevelStem>, List<StructureSection>> structures) {
    public static final StemFacts NONE = new StemFacts(Map.of(), Set.of(), Map.of());

    private static final double UNKNOWN = 0.0;

    public StemFacts {
        coordinateScales = Map.copyOf(coordinateScales);
        endTerrainStems = Set.copyOf(endTerrainStems);
        structures = Map.copyOf(structures);
    }

    @Nullable ShapeModel modDimension(ResourceKey<LevelStem> dimension, DimensionLayout overworld) {
        return ShapeDerivations.deriveShape(overworld.shape(), overworld.spans(), new DerivedDimension(dimension,
                this.terrainOf(dimension).isEndTerrain(), this.getCoordinateScale(LevelStem.OVERWORLD),
                this.getCoordinateScale(dimension)));
    }

    StemTerrain terrainOf(ResourceKey<LevelStem> dimension) {
        return new StemTerrain(dimension,
                StemTerrain.ofKey(dimension).isEndTerrain() || this.endTerrainStems.contains(dimension));
    }

    List<StructureSection> getStructures(ResourceKey<LevelStem> dimension) {
        return this.structures.getOrDefault(dimension, List.of());
    }

    public double getCoordinateScale(ResourceKey<LevelStem> dimension) {
        return this.coordinateScales.getOrDefault(dimension, UNKNOWN);
    }
}
