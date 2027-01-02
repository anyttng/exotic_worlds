package com.exoticworlds.shape.dimension;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.option.DimensionOption;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;

public interface DimensionShape {
    ResourceLocation getId();

    Component getName();

    Component getHint();

    ShapeStage getStage();

    Component describe(ShapeOptions options);

    ShapeModel spans(DimensionContext context);

    default boolean isOfferedIn(ResourceKey<LevelStem> dimension) {
        return true;
    }

    List<DimensionOption<?>> getParameters();

    ShapeOptions defaultOptions(StemTerrain stem);

    boolean canTakePresets();

    ShapeOptions withPreset(WorldLoopPresets preset, ShapeOptions options);

    Optional<ShapeOptions> optionsFor(ShapeModel spans);

    default @Nullable ShapeModel derive(ShapeModel overworld, DerivedDimension dimension) {
        return overworld.deriveDimension(dimension);
    }
}
