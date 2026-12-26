package com.exoticworlds.shape.dimension;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.StemTerrain;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.DerivedDimension;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.ShapeModel;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.option.DimensionOption;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;

public abstract class AbstractDimensionShape implements DimensionShape {
    private final ResourceLocation id;
    private final ShapeLogic logic;
    private final ShapeParameters parameters;

    protected AbstractDimensionShape(ResourceLocation id, ShapeLogic logic, ShapeParameters parameters) {
        this.id = id;
        this.logic = logic;
        this.parameters = parameters;
    }

    @Override
    public final ResourceLocation getId() {
        return this.id;
    }

    @Override
    public final ShapeModel spans(DimensionContext context) {
        return this.logic.spans(context);
    }

    @Override
    public final boolean isOfferedIn(ResourceKey<LevelStem> dimension) {
        return this.logic.isOfferedIn(dimension);
    }

    @Override
    public final List<DimensionOption<?>> getParameters() {
        return this.parameters.getAll();
    }

    @Override
    public final ShapeOptions defaultOptions(StemTerrain stem) {
        return this.parameters.defaultOptions(stem);
    }

    @Override
    public final boolean canTakePresets() {
        return this.logic.canTakePresets();
    }

    @Override
    public final ShapeOptions withPreset(WorldLoopPresets preset, ShapeOptions options) {
        return this.logic.withPreset(preset, options);
    }

    @Override
    public final Optional<ShapeOptions> optionsFor(ShapeModel spans) {
        return this.logic.optionsFor(spans);
    }

    @Override
    public final @Nullable FlatShape derive(FlatShape overworld, DerivedDimension dimension) {
        return this.logic.derive(overworld, dimension);
    }
}
