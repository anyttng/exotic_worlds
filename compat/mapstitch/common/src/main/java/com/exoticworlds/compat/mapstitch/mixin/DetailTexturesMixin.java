package com.exoticworlds.compat.mapstitch.mixin;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.exoticworlds.compat.map.AtlasTileCopies;
import com.exoticworlds.compat.map.AtlasTileMemo;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import me.pajic.mapstitch.detail.DetailTextures;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

@Mixin(DetailTextures.class)
public abstract class DetailTexturesMixin {
    private static final String MAP_POSITION = "Lme/pajic/mapstitch/detail/DetailTextures$MapPosition;";

    @Shadow
    @Final
    private static Map<Object, Integer> POSITIONS;

    @Unique
    private static final AtlasTileMemo exotic_worlds$TILE_MEMO = new AtlasTileMemo();

    @Coerce
    @WrapOperation(method = "neighbor",
            at = @At(value = "INVOKE", target = MAP_POSITION + "offset(II)" + MAP_POSITION))
    private static Object exotic_worlds$neighborAcrossEdge(@Coerce Object center, int stepX, int stepZ,
            Operation<Object> original) {
        Object neighbor = original.call(center, stepX, stepZ);
        if (POSITIONS.containsKey(neighbor)) {
            return neighbor;
        }

        MapPositionAccessor missing = (MapPositionAccessor) neighbor;
        int mapBlocks = AtlasTileCopies.MAP_PIXELS << missing.exotic_worlds$getScale();
        int x = missing.exotic_worlds$getX();
        int z = missing.exotic_worlds$getZ();
        List<AtlasTileCopies.TileCenter> centers =
                exotic_worlds$TILE_MEMO.copies(exotic_worlds$foldOf(missing), x, z, mapBlocks);
        for (AtlasTileCopies.TileCenter copy : centers.subList(1, centers.size())) {
            Object held = original.call(center, stepX + (copy.x() - x) / mapBlocks,
                    stepZ + (copy.z() - z) / mapBlocks);
            if (POSITIONS.containsKey(held)) {
                return held;
            }
        }

        return neighbor;
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static @Nullable WorldFold exotic_worlds$foldOf(MapPositionAccessor position) {
        return ClientFolds.of((ResourceKey<Level>) position.exotic_worlds$getDimension());
    }
}
