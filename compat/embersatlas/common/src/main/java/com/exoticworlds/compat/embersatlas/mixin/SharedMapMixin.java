package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.ShownCells;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.level.ChunkPos;

import dev.tysontheember.embersatlas.client.SharedMap;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(value = SharedMap.class, remap = false)
public abstract class SharedMapMixin {
    private static final String OWNER = "Ldev/tysontheember/embersatlas/client/SharedMap;";

    @Shadow
    private static double camX;

    @Shadow
    private static double camZ;

    @Unique
    private static @Nullable WorldFold exotic_worlds$fold;

    @Unique
    private static @Nullable ShownCells exotic_worlds$window;

    @WrapMethod(method = "view")
    private static void exotic_worlds$findWantedLand(MapWorld map, int minRegionX, int minRegionZ, int maxRegionX,
            int maxRegionZ, double centerX, double centerZ, Operation<Void> original) {
        original.call(map, minRegionX, minRegionZ, maxRegionX, maxRegionZ, centerX, centerZ);
        WorldFold fold = EmbersAtlasFold.of(map);
        exotic_worlds$fold = fold;
        exotic_worlds$window = fold == null
                ? null
                : ShownCells.of(fold, minRegionX * EmbersAtlasFold.REGION_BLOCKS,
                        minRegionZ * EmbersAtlasFold.REGION_BLOCKS,
                        (maxRegionX + 1) * EmbersAtlasFold.REGION_BLOCKS,
                        (maxRegionZ + 1) * EmbersAtlasFold.REGION_BLOCKS);
    }

    @ModifyExpressionValue(method = "tick", at = {
        @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = OWNER + "rx0:I"),
        @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = OWNER + "rz0:I")})
    private static int exotic_worlds$wantFrom(int original, @Local(ordinal = 1) long region) {
        ShownCells window = exotic_worlds$window;
        if (window == null) {
            return original;
        }

        return exotic_worlds$isWanted(window, region) ? Integer.MIN_VALUE : Integer.MAX_VALUE;
    }

    @ModifyExpressionValue(method = "tick", at = {
        @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = OWNER + "rx1:I"),
        @At(value = "FIELD", opcode = Opcodes.GETSTATIC, target = OWNER + "rz1:I")})
    private static int exotic_worlds$wantTo(int original, @Local(ordinal = 1) long region) {
        ShownCells window = exotic_worlds$window;
        if (window == null) {
            return original;
        }

        return exotic_worlds$isWanted(window, region) ? Integer.MAX_VALUE : Integer.MIN_VALUE;
    }

    @Expression("? * ? + ? * ?")
    @ModifyExpressionValue(method = "tick", at = @At("MIXINEXTRAS:EXPRESSION"))
    private static double exotic_worlds$measureAcrossEdge(double original, @Local(ordinal = 1) long region) {
        WorldFold fold = exotic_worlds$fold;
        return fold == null ? original : EmbersAtlasFold.sqrDistanceToRegionBlocks(fold, camX, camZ, region);
    }

    @Unique
    private static boolean exotic_worlds$isWanted(ShownCells window, long region) {
        ChunkPos cell = ChunkPositions.unpack(region);
        return window.isShowingCell(ChunkPositions.getX(cell), ChunkPositions.getZ(cell),
                EmbersAtlasFold.REGION_BLOCKS);
    }
}
