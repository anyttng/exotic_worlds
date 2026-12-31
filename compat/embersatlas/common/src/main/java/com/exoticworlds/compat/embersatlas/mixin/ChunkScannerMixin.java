package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.world.level.ChunkPos;

import dev.tysontheember.embersatlas.map.MapWorld;
import dev.tysontheember.embersatlas.map.Region;

@Mixin(targets = "dev.tysontheember.embersatlas.map.ChunkScanner", remap = false)
public abstract class ChunkScannerMixin {
    private static final String STORED_CHUNK = "storedChunk";

    @WrapOperation(method = "scan",
            at = @At(value = "INVOKE",
                    target = "Ldev/tysontheember/embersatlas/map/MapWorld;region(II)"
                            + "Ldev/tysontheember/embersatlas/map/Region;"))
    private static Region exotic_worlds$foldRegion(MapWorld map, int regionX, int regionZ, Operation<Region> original,
            @Local(argsOnly = true, ordinal = 0) int chunkX, @Local(argsOnly = true, ordinal = 1) int chunkZ,
            @Share(STORED_CHUNK) LocalRef<@Nullable ChunkPos> stored) {
        WorldFold fold = EmbersAtlasFold.of(map);
        if (fold == null) {
            return original.call(map, regionX, regionZ);
        }

        ChunkPos folded = EmbersAtlasFold.foldChunk(fold, chunkX, chunkZ);
        stored.set(folded);
        return original.call(map, EmbersAtlasFold.regionOfChunk(ChunkPositions.getX(folded)),
                EmbersAtlasFold.regionOfChunk(ChunkPositions.getZ(folded)));
    }

    @Expression("? & 511")
    @ModifyExpressionValue(method = "scan", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 0))
    private static int exotic_worlds$foldColumnX(int original,
            @Share(STORED_CHUNK) LocalRef<@Nullable ChunkPos> stored) {
        ChunkPos chunk = stored.get();
        return chunk == null ? original : EmbersAtlasFold.localBlockInChunk(ChunkPositions.getX(chunk), original);
    }

    @Expression("? & 511")
    @ModifyExpressionValue(method = "scan", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 1))
    private static int exotic_worlds$foldColumnZ(int original,
            @Share(STORED_CHUNK) LocalRef<@Nullable ChunkPos> stored) {
        ChunkPos chunk = stored.get();
        return chunk == null ? original : EmbersAtlasFold.localBlockInChunk(ChunkPositions.getZ(chunk), original);
    }
}
