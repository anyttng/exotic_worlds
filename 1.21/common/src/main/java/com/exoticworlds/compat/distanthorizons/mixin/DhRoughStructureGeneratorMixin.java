package com.exoticworlds.compat.distanthorizons.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.distanthorizons.DhInjectionTargets;
import com.exoticworlds.compat.distanthorizons.DhStructureCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.uber.nullaway.annotations.Initializer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

@Mixin(targets = {DhInjectionTargets.ROUGH_STRUCTURE_GENERATOR_NEOFORGE,
        DhInjectionTargets.ROUGH_STRUCTURE_GENERATOR}, remap = false)
public class DhRoughStructureGeneratorMixin {
    @Unique
    private ServerLevel exotic_worlds$level;

    @Initializer
    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$rememberLevel(CallbackInfo ci, @Local(argsOnly = true) ServerLevel level) {
        this.exotic_worlds$level = level;
    }

    @WrapMethod(method = "getStructuresInBounds")
    private List<Object> exotic_worlds$gatherAcrossTheSeam(int minBlockX, int minBlockZ, int maxBlockX, int maxBlockZ,
            Operation<List<Object>> original) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.exotic_worlds$level);
        if (fold == null) {
            return original.call(minBlockX, minBlockZ, maxBlockX, maxBlockZ);
        }

        List<Object> structures = new ArrayList<>();
        for (WorldCopies.Copy copy : DhStructureCopies.meeting(fold, minBlockX, minBlockZ, maxBlockX, maxBlockZ)) {
            DhStructureCopies.addMoved(structures, original.call(minBlockX - copy.dx(), minBlockZ - copy.dz(),
                    maxBlockX - copy.dx(), maxBlockZ - copy.dz()), copy);
        }

        return structures;
    }

    @ModifyReturnValue(method = "isStructureChunkPos", at = @At("RETURN"))
    private boolean exotic_worlds$startInsideTheBounds(boolean original, @Local(argsOnly = true) ChunkPos chunkPos) {
        WorldFold fold = original ? WorldLoopAttachments.getWrappedFold(this.exotic_worlds$level) : null;
        return original && (fold == null || !fold.isOver(chunkPos));
    }
}
