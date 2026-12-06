package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.engine.level.BoundLevelFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;

@Mixin(ServerChunkCache.class)
public class ServerChunkCacheMixin {
    @Shadow
    @Final
    ServerLevel level;

    @Unique
    private final BoundLevelFold exotic_worlds$bound = new BoundLevelFold();

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$bindLevel(CallbackInfo ci) {
        this.exotic_worlds$bound.bind(this.level);
    }

    @ModifyVariable(method = "getChunkFutureMainThread", at = @At("HEAD"), argsOnly = true, index = 2)
    private int exotic_worlds$wrapRequestedChunk(int chunkZ, @Local(argsOnly = true, ordinal = 0) LocalIntRef chunkX) {
        return exotic_worlds$foldChunkArgs(chunkX, chunkZ);
    }

    @ModifyVariable(
            method = {"addTicketWithRadius", "removeTicketWithRadius", "addTicketAndLoadWithRadius"},
            at = @At("HEAD"),
            argsOnly = true)
    private ChunkPos exotic_worlds$foldTicketCenter(ChunkPos pos) {
        return this.exotic_worlds$bound.getFold().fold(pos);
    }

    @ModifyVariable(method = "getChunkNow", at = @At("HEAD"), argsOnly = true, index = 2)
    private int exotic_worlds$wrapChunk(int chunkZ, @Local(argsOnly = true, ordinal = 0) LocalIntRef chunkX) {
        return exotic_worlds$foldChunkArgs(chunkX, chunkZ);
    }

    @ModifyVariable(method = "hasChunk", at = @At("HEAD"), argsOnly = true, index = 2)
    private int exotic_worlds$wrapPresenceChunk(int chunkZ, @Local(argsOnly = true, ordinal = 0) LocalIntRef chunkX) {
        return exotic_worlds$foldChunkArgs(chunkX, chunkZ);
    }

    @ModifyVariable(method = "getChunkForLighting", at = @At("HEAD"), argsOnly = true, index = 2)
    private int exotic_worlds$wrapLightingChunk(int chunkZ, @Local(argsOnly = true, ordinal = 0) LocalIntRef chunkX) {
        return exotic_worlds$foldChunkArgs(chunkX, chunkZ);
    }

    @ModifyVariable(method = "onLightUpdate", at = @At("HEAD"), argsOnly = true)
    private SectionPos exotic_worlds$foldLightUpdateSection(SectionPos pos) {
        return this.exotic_worlds$bound.getFold().fold(pos);
    }

    @ModifyVariable(method = "blockChanged", at = @At("HEAD"), argsOnly = true)
    private BlockPos exotic_worlds$wrapChangedBlock(BlockPos pos) {
        return this.exotic_worlds$bound.getFold().fold(pos);
    }

    @ModifyExpressionValue(
            method = InjectionTargets.SERVER_CHUNK_CACHE_TICK_CHUNKS,
            at = @At(value = "INVOKE", target = InjectionTargets.NATURAL_SPAWNER_CREATE_STATE))
    private NaturalSpawner.SpawnState exotic_worlds$bindSpawnPotentialToLevel(NaturalSpawner.SpawnState spawnState) {
        ((FoldHolder) spawnState.spawnPotential).exotic_worlds$setFold(this.exotic_worlds$bound.getFold());
        return spawnState;
    }

    @Unique
    private int exotic_worlds$foldChunkArgs(LocalIntRef chunkX, int chunkZ) {
        long folded = this.exotic_worlds$bound.foldChunkKey(chunkX.get(), chunkZ);
        chunkX.set(ChunkPos.getX(folded));
        return ChunkPos.getZ(folded);
    }
}
