package com.exoticworlds.compat.apprenticecodex.mixin;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.engine.gen.structure.AddedStructureStarts;
import com.exoticworlds.engine.gen.structure.SpreadRingScan;
import com.exoticworlds.mixin.StructureManagerAccessor;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

@Mixin(targets = "jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService$RandomSpreadSearchTask",
        remap = false)
public abstract class RandomSpreadSearchTaskMixin {
    @Shadow
    @Final
    private RandomSpreadStructurePlacement placement;

    @Shadow
    @Final
    private int spacing;

    @Shadow
    @Final
    private int originRegionX;

    @Shadow
    @Final
    private int originRegionZ;

    @Unique
    private @Nullable SpreadRingScan exotic_worlds$scan;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$scanTheFoldedGrid(CallbackInfo ci, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) BlockPos origin) {
        CarriedShape carried = GeneratorShapes.getCarriedShape(level.getChunkSource().getGenerator());
        if (carried == null) {
            return;
        }

        AddedStructureStarts added = AddedStructureStarts.of(level.getChunkSource().getGeneratorState(),
                ((StructureManagerAccessor) level.structureManager()).exotic_worlds$getStructureCheck(), carried,
                level.dimension());
        this.exotic_worlds$scan = SpreadRingScan.of(carried.getFold(), added, this.placement, level.getSeed(),
                new ChunkPos(origin));
    }

    @ModifyExpressionValue(method = "nextRegion", at = @At(value = "FIELD",
            target = "Ljp/aquafactory/apprenticecodex/spell/searchbeacon/SearchBeaconSearchService$RandomSpreadSearchTask;maxRing:I",
            opcode = Opcodes.GETFIELD))
    private int exotic_worlds$ringPastThePartialCells(int maxRing) {
        return this.exotic_worlds$scan == null ? maxRing : maxRing + 1;
    }

    @ModifyExpressionValue(method = "advance", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;getPotentialStructureChunk(JII)Lnet/minecraft/world/level/ChunkPos;"))
    private ChunkPos exotic_worlds$cellThroughTheSeam(ChunkPos raw, @Local(argsOnly = true) ServerLevel level) {
        SpreadRingScan scan = this.exotic_worlds$scan;
        if (scan == null) {
            return raw;
        }

        PlacementSearchTaskAccessor task = (PlacementSearchTaskAccessor) this;
        ChunkPos[] picked = new ChunkPos[1];
        scan.cell(Math.floorDiv(raw.x, this.spacing) - this.originRegionX,
                Math.floorDiv(raw.z, this.spacing) - this.originRegionZ,
                candidate -> {
                    picked[0] = candidate;
                    return null;
                },
                start -> start.structure().value() == task.exotic_worlds$getStructure()
                        ? exotic_worlds$resolveAddedStart(level, task, start.chunk())
                        : null);
        return picked[0] == null
                ? raw
                : WorldLoopAttachments.getFold(level).nearestCopy(new ChunkPos(task.exotic_worlds$getOrigin()),
                        picked[0]);
    }

    @WrapOperation(method = "advance", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/placement/RandomSpreadStructurePlacement;isStructureChunk(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;II)Z"))
    private boolean exotic_worlds$askAboutTheFoldedChunk(RandomSpreadStructurePlacement placement,
            ChunkGeneratorStructureState state, int chunkX, int chunkZ, Operation<Boolean> original,
            @Local(argsOnly = true) ServerLevel level) {
        ChunkPos folded = WorldLoopAttachments.getFold(level).fold(new ChunkPos(chunkX, chunkZ));
        return original.call(placement, state, folded.x, folded.z);
    }

    @Unique
    private @Nullable Object exotic_worlds$resolveAddedStart(ServerLevel level, PlacementSearchTaskAccessor task,
            ChunkPos chunk) {
        SearchBeaconSearchService.LocatedStructure located =
                SearchBeaconSearchServiceInvoker.exotic_worlds$tryResolveLocatedStructure(level,
                        task.exotic_worlds$getOrigin(), task.exotic_worlds$getStructure(), this.placement,
                        task.exotic_worlds$getStructureId(), task.exotic_worlds$getState(), chunk,
                        task.exotic_worlds$getMaxDistanceSq(), task.exotic_worlds$getProcessedStarts());
        if (located != null) {
            task.exotic_worlds$getPendingResults().add(located);
        }

        return null;
    }
}
