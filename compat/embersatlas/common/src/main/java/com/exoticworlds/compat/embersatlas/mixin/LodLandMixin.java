package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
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

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.world.level.ChunkPos;

import dev.tysontheember.embersatlas.client.lod.LodLand;

@Mixin(value = LodLand.class, remap = false)
public abstract class LodLandMixin {
    private static final String CONSIDERED = "considered";

    @Shadow
    private static int playerRx;

    @Shadow
    private static int playerRz;

    @Shadow
    private static double centerX;

    @Shadow
    private static double centerZ;

    @WrapOperation(method = "tick",
            at = @At(value = "INVOKE", target = "Ldev/tysontheember/embersatlas/client/lod/LodLand;consider(J)V",
                    ordinal = 1))
    private static void exotic_worlds$considerInsideWorld(long region, Operation<Void> original,
            @Share(CONSIDERED) LocalRef<@Nullable LongOpenHashSet> considered) {
        WorldFold fold = EmbersAtlasFold.getCurrent();
        if (fold == null) {
            original.call(region);
            return;
        }

        LongOpenHashSet seen = considered.get();
        if (seen == null) {
            seen = new LongOpenHashSet();
            considered.set(seen);
        }

        ChunkPos cell = ChunkPositions.unpack(region);
        for (long folded : EmbersAtlasFold.regionsAround(fold, ChunkPositions.getX(cell), ChunkPositions.getZ(cell), 0)) {
            if (seen.add(folded)) {
                original.call(folded);
            }
        }
    }

    @Expression("? * ? + ? * ?")
    @ModifyExpressionValue(method = "consider", at = @At("MIXINEXTRAS:EXPRESSION"))
    private static double exotic_worlds$measureAcrossEdge(double original, @Local(argsOnly = true) long region) {
        WorldFold fold = EmbersAtlasFold.getCurrent();
        return fold == null
                ? original
                : EmbersAtlasFold.sqrDistanceToRegionBlocks(fold, centerX, centerZ, region);
    }

    @ModifyExpressionValue(method = "advance",
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Ldev/tysontheember/embersatlas/client/lod/LodLand;playerRx:I"))
    private static int exotic_worlds$nearestPlayerRegionX(int original, @Local(ordinal = 0) long region) {
        ChunkPos nearest = exotic_worlds$nearestPlayerRegion(region);
        return nearest == null ? original : ChunkPositions.getX(nearest);
    }

    @ModifyExpressionValue(method = "advance",
            at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
                    target = "Ldev/tysontheember/embersatlas/client/lod/LodLand;playerRz:I"))
    private static int exotic_worlds$nearestPlayerRegionZ(int original, @Local(ordinal = 0) long region) {
        ChunkPos nearest = exotic_worlds$nearestPlayerRegion(region);
        return nearest == null ? original : ChunkPositions.getZ(nearest);
    }

    @Unique
    private static @Nullable ChunkPos exotic_worlds$nearestPlayerRegion(long region) {
        WorldFold fold = EmbersAtlasFold.getCurrent();
        return fold == null ? null : EmbersAtlasFold.nearestRegion(fold, region, playerRx, playerRz);
    }
}
