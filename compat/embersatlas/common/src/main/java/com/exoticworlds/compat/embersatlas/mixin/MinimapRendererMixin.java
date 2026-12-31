package com.exoticworlds.compat.embersatlas.mixin;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.RegionQuad;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.core.BlockPos;

import dev.tysontheember.embersatlas.client.MinimapRenderer;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(MinimapRenderer.class)
public abstract class MinimapRendererMixin {
    private static final int REGION_BLOCKS = EmbersAtlasFold.REGION_BLOCKS;
    private static final int CHUNK_BLOCKS = EmbersAtlasFold.CHUNK_BLOCKS;

    @Unique
    private static WorldCopies.@Nullable Piece exotic_worlds$drawnPiece;

    @WrapMethod(method = "drawRegions")
    private static void exotic_worlds$drawRegionCopies(MapWorld map, Matrix4f matrix, double centerX, double centerZ,
            int minRegionX, int maxRegionX, int minRegionZ, int maxRegionZ, boolean isLight, Operation<Void> original) {
        WorldFold fold = EmbersAtlasFold.of(map);
        if (fold == null) {
            original.call(map, matrix, centerX, centerZ, minRegionX, maxRegionX, minRegionZ, maxRegionZ, isLight);
            return;
        }

        try {
            for (WorldCopies.Piece piece : WorldCopies.pieces(fold, minRegionX * REGION_BLOCKS,
                    minRegionZ * REGION_BLOCKS, (maxRegionX + 1) * REGION_BLOCKS, (maxRegionZ + 1) * REGION_BLOCKS)) {
                exotic_worlds$drawnPiece = piece;
                original.call(map, matrix, centerX - piece.copy().dx(), centerZ - piece.copy().dz(),
                        EmbersAtlasFold.regionOfBlock(piece.minX()), EmbersAtlasFold.regionOfBlock(piece.maxX() - 1),
                        EmbersAtlasFold.regionOfBlock(piece.minZ()), EmbersAtlasFold.regionOfBlock(piece.maxZ() - 1),
                        isLight);
            }
        } finally {
            exotic_worlds$drawnPiece = null;
        }
    }

    @ModifyVariable(method = "drawRegions", at = @At("STORE"), ordinal = 0)
    private static float exotic_worlds$clipWest(float left, @Local(ordinal = 4) int regionZ,
            @Local(ordinal = 5) int regionX) {
        RegionQuad quad = exotic_worlds$quadOf(regionX, regionZ);
        return quad == null ? left : left + quad.minX();
    }

    @ModifyVariable(method = "drawRegions", at = @At("STORE"), ordinal = 1)
    private static float exotic_worlds$clipNorth(float top, @Local(ordinal = 4) int regionZ,
            @Local(ordinal = 5) int regionX) {
        RegionQuad quad = exotic_worlds$quadOf(regionX, regionZ);
        return quad == null ? top : top + quad.minZ();
    }

    @Definition(id = "left", local = @Local(type = float.class, ordinal = 0))
    @Expression("left + 512.0")
    @ModifyExpressionValue(method = "drawRegions", at = @At("MIXINEXTRAS:EXPRESSION"))
    private static float exotic_worlds$clipEast(float right, @Local(ordinal = 4) int regionZ,
            @Local(ordinal = 5) int regionX) {
        RegionQuad quad = exotic_worlds$quadOf(regionX, regionZ);
        return quad == null ? right : right - REGION_BLOCKS + (quad.maxX() - quad.minX());
    }

    @Definition(id = "top", local = @Local(type = float.class, ordinal = 1))
    @Expression("top + 512.0")
    @ModifyExpressionValue(method = "drawRegions", at = @At("MIXINEXTRAS:EXPRESSION"))
    private static float exotic_worlds$clipSouth(float bottom, @Local(ordinal = 4) int regionZ,
            @Local(ordinal = 5) int regionX) {
        RegionQuad quad = exotic_worlds$quadOf(regionX, regionZ);
        return quad == null ? bottom : bottom - REGION_BLOCKS + (quad.maxZ() - quad.minZ());
    }

    @WrapOperation(method = "drawRegions",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setUv(FF)"
                            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static VertexConsumer exotic_worlds$clipTexture(VertexConsumer vertex, float u, float v,
            Operation<VertexConsumer> original, @Local(ordinal = 4) int regionZ, @Local(ordinal = 5) int regionX,
            @Local(argsOnly = true) boolean isLight) {
        RegionQuad quad = exotic_worlds$quadOf(regionX, regionZ);
        return quad == null
                ? original.call(vertex, u, v)
                : original.call(vertex, quad.textureU(u, isLight), quad.textureV(v, isLight));
    }

    @WrapMethod(method = "upload")
    private static int exotic_worlds$uploadRegionCopies(MapWorld map, boolean isDrawn, int minRegionX, int maxRegionX,
            int minRegionZ, int maxRegionZ, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ, int budget,
            Operation<Integer> original) {
        WorldFold fold = EmbersAtlasFold.of(map);
        if (fold == null) {
            return original.call(map, isDrawn, minRegionX, maxRegionX, minRegionZ, maxRegionZ, minChunkX, minChunkZ,
                    maxChunkX, maxChunkZ, budget);
        }

        int left = budget;
        for (WorldCopies.Piece piece : WorldCopies.pieces(fold, minChunkX * CHUNK_BLOCKS, minChunkZ * CHUNK_BLOCKS,
                (maxChunkX + 1) * CHUNK_BLOCKS, (maxChunkZ + 1) * CHUNK_BLOCKS)) {
            left = original.call(map, isDrawn, EmbersAtlasFold.regionOfBlock(piece.minX()),
                    EmbersAtlasFold.regionOfBlock(piece.maxX() - 1), EmbersAtlasFold.regionOfBlock(piece.minZ()),
                    EmbersAtlasFold.regionOfBlock(piece.maxZ() - 1), Math.floorDiv(piece.minX(), CHUNK_BLOCKS),
                    Math.floorDiv(piece.minZ(), CHUNK_BLOCKS), Math.floorDiv(piece.maxX() - 1, CHUNK_BLOCKS),
                    Math.floorDiv(piece.maxZ() - 1, CHUNK_BLOCKS), left);
        }

        return left;
    }

    @WrapOperation(method = "infoLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getX()I"))
    private static int exotic_worlds$foldReadoutX(BlockPos pos, Operation<Integer> original) {
        return original.call(ClientFolds.fold(EmbersAtlasFold.getCurrent(), pos));
    }

    @WrapOperation(method = "infoLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getZ()I"))
    private static int exotic_worlds$foldReadoutZ(BlockPos pos, Operation<Integer> original) {
        return original.call(ClientFolds.fold(EmbersAtlasFold.getCurrent(), pos));
    }

    @Unique
    private static @Nullable RegionQuad exotic_worlds$quadOf(int regionX, int regionZ) {
        WorldCopies.Piece piece = exotic_worlds$drawnPiece;
        return piece == null ? null : RegionQuad.of(piece, regionX, regionZ);
    }
}
