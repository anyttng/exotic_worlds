package com.exoticworlds.compat.embersatlas.mixin;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.DrawnLand;
import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.NearRegions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import dev.tysontheember.embersatlas.map.MapWorld;
import dev.tysontheember.embersatlas.map.Region;

@Mixin(value = MapWorld.class, remap = false)
public abstract class MapWorldMixin {
    private static final String REGION_KEY = "Ldev/tysontheember/embersatlas/map/Region;key(II)J";
    private static final String REGION_COLUMN = "Ldev/tysontheember/embersatlas/map/Region;column(II)J";
    private static final String STORED_CHUNK = "storedChunk";
    private static final int DRAWN_REACH_REGIONS = 3;
    private static final int PINNED_REACH_REGIONS = 1;

    @Shadow
    @Final
    private Long2ObjectOpenHashMap<Region> regions;

    @Shadow
    private int playerRx;

    @Shadow
    private int playerRz;

    @Shadow
    private boolean passive;

    @Shadow
    private boolean viewActive;

    @Unique
    private final NearRegions exotic_worlds$drawnRegions = new NearRegions(DRAWN_REACH_REGIONS);

    @Unique
    private final NearRegions exotic_worlds$pinnedRegions = new NearRegions(PINNED_REACH_REGIONS);

    @Shadow
    abstract Region peek(int regionX, int regionZ);

    @Shadow
    private static void markEdge(Region region, int tile) {
        throw new AssertionError();
    }

    @WrapOperation(method = "blockChanged", at = @At(value = "INVOKE", target = REGION_KEY))
    private long exotic_worlds$foldChangedRegion(int regionX, int regionZ, Operation<Long> original,
            @Local(argsOnly = true, ordinal = 0) int blockX, @Local(argsOnly = true, ordinal = 2) int blockZ) {
        BlockPos stored = exotic_worlds$foldBlock(blockX, blockZ);
        return original.call(EmbersAtlasFold.regionOfBlock(stored.getX()),
                EmbersAtlasFold.regionOfBlock(stored.getZ()));
    }

    @WrapOperation(method = "blockChanged", at = @At(value = "INVOKE", target = REGION_COLUMN))
    private long exotic_worlds$foldChangedColumn(Region region, int localX, int localZ, Operation<Long> original,
            @Local(argsOnly = true, ordinal = 0) int blockX, @Local(argsOnly = true, ordinal = 2) int blockZ) {
        BlockPos stored = exotic_worlds$foldBlock(blockX, blockZ);
        return original.call(region, EmbersAtlasFold.localBlock(stored.getX()),
                EmbersAtlasFold.localBlock(stored.getZ()));
    }

    @WrapOperation(method = {"heightAt", "glowAt", "biomeAt"}, at = @At(value = "INVOKE", target = REGION_KEY))
    private long exotic_worlds$foldReadRegion(int regionX, int regionZ, Operation<Long> original,
            @Local(argsOnly = true, ordinal = 0) int blockX, @Local(argsOnly = true, ordinal = 1) int blockZ) {
        BlockPos stored = exotic_worlds$foldBlock(blockX, blockZ);
        return original.call(EmbersAtlasFold.regionOfBlock(stored.getX()),
                EmbersAtlasFold.regionOfBlock(stored.getZ()));
    }

    @WrapOperation(method = {"heightAt", "glowAt", "biomeAt"}, at = @At(value = "INVOKE", target = REGION_COLUMN))
    private long exotic_worlds$foldReadColumn(Region region, int localX, int localZ, Operation<Long> original,
            @Local(argsOnly = true, ordinal = 0) int blockX, @Local(argsOnly = true, ordinal = 1) int blockZ) {
        BlockPos stored = exotic_worlds$foldBlock(blockX, blockZ);
        return original.call(region, EmbersAtlasFold.localBlock(stored.getX()),
                EmbersAtlasFold.localBlock(stored.getZ()));
    }

    @WrapOperation(method = "relight", at = @At(value = "INVOKE", target = REGION_KEY))
    private long exotic_worlds$foldRelitRegion(int regionX, int regionZ, Operation<Long> original,
            @Local(ordinal = 0) long chunkKey, @Share(STORED_CHUNK) LocalRef<ChunkPos> stored) {
        ChunkPos chunk = ChunkPositions.unpack(chunkKey);
        ChunkPos folded = exotic_worlds$foldChunk(ChunkPositions.getX(chunk), ChunkPositions.getZ(chunk));
        stored.set(folded);
        return original.call(EmbersAtlasFold.regionOfChunk(ChunkPositions.getX(folded)),
                EmbersAtlasFold.regionOfChunk(ChunkPositions.getZ(folded)));
    }

    @Expression("? & 511")
    @ModifyExpressionValue(method = "relight", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 0))
    private int exotic_worlds$foldRelitColumnZ(int original, @Share(STORED_CHUNK) LocalRef<ChunkPos> stored) {
        return EmbersAtlasFold.localBlockInChunk(ChunkPositions.getZ(stored.get()), original);
    }

    @Expression("? & 511")
    @ModifyExpressionValue(method = "relight", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 1))
    private int exotic_worlds$foldRelitColumnX(int original, @Share(STORED_CHUNK) LocalRef<ChunkPos> stored) {
        return EmbersAtlasFold.localBlockInChunk(ChunkPositions.getX(stored.get()), original);
    }

    @WrapMethod(method = "markRasterDirty")
    private void exotic_worlds$foldChangedTiles(int chunkX, int chunkZ, int minX, int minZ, int maxX, int maxZ,
            Operation<Void> original) {
        ChunkPos folded = exotic_worlds$foldChunk(chunkX, chunkZ);
        original.call(ChunkPositions.getX(folded), ChunkPositions.getZ(folded), minX, minZ, maxX, maxZ);
    }

    @WrapMethod(method = "markTile")
    private void exotic_worlds$foldTile(int chunkX, int chunkZ, int regionX, int regionZ, Operation<Void> original) {
        ChunkPos folded = exotic_worlds$foldChunk(chunkX, chunkZ);
        original.call(ChunkPositions.getX(folded), ChunkPositions.getZ(folded), regionX, regionZ);
    }

    @Inject(method = "merge", at = @At("RETURN"))
    private void exotic_worlds$markAcrossEdge(CallbackInfo ci, @Local(argsOnly = true) Region region) {
        for (long key : EmbersAtlasFold.chunksAcrossEdge(exotic_worlds$getFold(), region.rx, region.rz)) {
            ChunkPos chunk = ChunkPositions.unpack(key);
            markEdge(this.regions.get(ChunkPositions.pack(EmbersAtlasFold.regionOfChunk(ChunkPositions.getX(chunk)),
                    EmbersAtlasFold.regionOfChunk(ChunkPositions.getZ(chunk)))), EmbersAtlasFold.tileOf(chunk));
        }
    }

    @ModifyVariable(method = "send", at = @At("STORE"))
    private Region[] exotic_worlds$addRegionsAcrossEdge(Region[] near, @Local(ordinal = 0) Region region) {
        long[] across = EmbersAtlasFold.regionsShadingAcrossEdge(exotic_worlds$getFold(), region.rx, region.rz);
        Region[] extended = Arrays.copyOf(near, near.length + across.length);
        for (int i = 0; i < across.length; i++) {
            ChunkPos cell = ChunkPositions.unpack(across[i]);
            extended[near.length + i] = peek(ChunkPositions.getX(cell), ChunkPositions.getZ(cell));
        }

        return extended;
    }

    @WrapOperation(method = "rasterDirty",
            at = @At(value = "INVOKE", target = "Ldev/tysontheember/embersatlas/map/MapWorld;rasterRings(IIIJZ)Z"))
    private boolean exotic_worlds$drawRingsAcrossEdge(MapWorld map, int chunkX, int chunkZ, int rings, long deadline,
            boolean isView, Operation<Boolean> original) {
        for (ChunkPos center : EmbersAtlasFold.canonicalCenters(exotic_worlds$getFold(), chunkX, chunkZ, rings)) {
            if (!original.call(map, ChunkPositions.getX(center), ChunkPositions.getZ(center), rings, deadline,
                    isView)) {
                return false;
            }
        }

        return true;
    }

    @ModifyReturnValue(method = "near", at = @At("RETURN"))
    private boolean exotic_worlds$nearAcrossEdge(boolean original, Region region) {
        if (original) {
            return true;
        }

        WorldFold fold = exotic_worlds$getFold();
        boolean isOnWorldMap = fold != null && this.viewActive && DrawnLand.isRemembered(region.rx, region.rz);
        return isOnWorldMap || (!this.passive && this.exotic_worlds$drawnRegions.isNear(fold, this.playerRx,
                this.playerRz, region.rx, region.rz));
    }

    @ModifyReturnValue(method = "pinned", at = @At("RETURN"))
    private boolean exotic_worlds$pinnedAcrossEdge(boolean original, Region region) {
        return original || (!this.passive && this.exotic_worlds$pinnedRegions.isNear(exotic_worlds$getFold(),
                this.playerRx, this.playerRz, region.rx, region.rz));
    }

    @ModifyReturnValue(method = "have", at = @At("RETURN"))
    private long @Nullable [] exotic_worlds$holdOutsideWorld(long @Nullable [] original, int regionX, int regionZ,
            int sources) {
        WorldFold fold = exotic_worlds$getFold();
        return original == null || fold == null
                ? original
                : EmbersAtlasFold.withOutsideHeld(fold, regionX, regionZ, original);
    }

    @Unique
    private @Nullable WorldFold exotic_worlds$getFold() {
        return EmbersAtlasFold.of((MapWorld) (Object) this);
    }

    @Unique
    private BlockPos exotic_worlds$foldBlock(int blockX, int blockZ) {
        return EmbersAtlasFold.foldBlock(exotic_worlds$getFold(), blockX, blockZ);
    }

    @Unique
    private ChunkPos exotic_worlds$foldChunk(int chunkX, int chunkZ) {
        return EmbersAtlasFold.foldChunk(exotic_worlds$getFold(), chunkX, chunkZ);
    }
}
