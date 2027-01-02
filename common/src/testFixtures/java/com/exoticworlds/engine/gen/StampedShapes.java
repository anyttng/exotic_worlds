package com.exoticworlds.engine.gen;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.shape.flat.model.FlatShape;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;

public final class StampedShapes {
    public static @Nullable FlatShape getShape(WorldDimensions dimensions, ResourceKey<LevelStem> key) {
        CarriedShape carried = ShapedDimensions.getCarriedShape(dimensions, key);
        return carried != null && carried.getShape() instanceof FlatShape flat ? flat : null;
    }

    private StampedShapes() {
    }
}
