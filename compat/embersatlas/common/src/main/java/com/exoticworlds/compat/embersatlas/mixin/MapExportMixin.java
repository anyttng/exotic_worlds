package com.exoticworlds.compat.embersatlas.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.ShownCells;
import com.exoticworlds.compat.map.WorldCopies;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;

import dev.tysontheember.embersatlas.client.MapExport;

@Mixin(value = MapExport.class, remap = false)
public abstract class MapExportMixin {
    private static final String JOB = "Ldev/tysontheember/embersatlas/client/MapExport$Job;";

    @Unique
    private static WorldCopies.Copy exotic_worlds$writtenCopy = WorldCopies.IDENTITY;

    @WrapMethod(method = "copy")
    private static void exotic_worlds$writeCopies(@Coerce Object job, int[] pixels, int regionX, int regionZ,
            Operation<Void> original) {
        ShownCells shown = ((ShownCells.Holder) job).exotic_worlds$getShownCells();
        if (shown == null) {
            original.call(job, pixels, regionX, regionZ);
            return;
        }

        try {
            for (WorldCopies.Copy copy : shown.copiesOfRegion(regionX, regionZ)) {
                exotic_worlds$writtenCopy = copy;
                original.call(job, pixels, regionX, regionZ);
            }
        } finally {
            exotic_worlds$writtenCopy = WorldCopies.IDENTITY;
        }
    }

    @ModifyExpressionValue(method = "copy",
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = JOB + "x0:I"))
    private static int exotic_worlds$startOfCopyX(int original) {
        return original - exotic_worlds$writtenCopy.dx();
    }

    @ModifyExpressionValue(method = "copy",
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = JOB + "z0:I"))
    private static int exotic_worlds$startOfCopyZ(int original) {
        return original - exotic_worlds$writtenCopy.dz();
    }

    @ModifyArg(method = "copy", index = 1,
            at = @At(value = "INVOKE", target = "Ldev/tysontheember/embersatlas/client/MapExport;average([IIII)I"))
    private static int exotic_worlds$sampleInsideRegionX(int localX, @Local(ordinal = 3) int box) {
        return Math.min(localX, EmbersAtlasFold.REGION_BLOCKS - box);
    }

    @ModifyArg(method = "copy", index = 2,
            at = @At(value = "INVOKE", target = "Ldev/tysontheember/embersatlas/client/MapExport;average([IIII)I"))
    private static int exotic_worlds$sampleInsideRegionZ(int localZ, @Local(ordinal = 3) int box) {
        return Math.min(localZ, EmbersAtlasFold.REGION_BLOCKS - box);
    }
}
