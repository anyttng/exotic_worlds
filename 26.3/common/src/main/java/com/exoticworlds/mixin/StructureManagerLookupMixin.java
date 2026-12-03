package com.exoticworlds.mixin;

import java.util.List;
import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.exoticworlds.engine.gen.structure.FramedStarts;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

@Mixin(StructureManager.class)
public class StructureManagerLookupMixin {
    @Shadow
    @Final
    private LevelAccessor level;

    @WrapMethod(
            method = "startsForStructure(IILjava/util/function/Predicate;)Ljava/util/List;")
    private List<StructureStart> exotic_worlds$startsInTheAskingChunksFrame(int chunkX, int chunkZ, Predicate<Structure> matcher,
            Operation<List<StructureStart>> original) {
        return FramedStarts.framedToward(this.level, original.call(chunkX, chunkZ, matcher), new ChunkPos(chunkX, chunkZ));
    }

    @WrapMethod(method = "structureHasPieceAt(IIILnet/minecraft/world/level/levelgen/structure/StructureStart;)Z")
    private boolean exotic_worlds$piecesThroughSeam(int x, int y, int z, StructureStart start, Operation<Boolean> original) {
        if (!start.isValid()) {
            return original.call(x, y, z, start);
        }

        BlockPos seated = NearestCopy.toward(WorldLoopAttachments.getFoldOfReader(this.level),
                start.getBoundingBox(), new BlockPos(x, y, z));
        return original.call(seated.getX(), y, seated.getZ(), start);
    }
}
