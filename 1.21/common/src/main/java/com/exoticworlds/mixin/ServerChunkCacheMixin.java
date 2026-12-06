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

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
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

    @ModifyExpressionValue(
            method = {"getChunkNow", "getChunkForLighting"},
            at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_PACK))
    private long exotic_worlds$foldChunkKey(long chunkKey) {
        return this.exotic_worlds$bound.getFold().foldChunkKey(chunkKey);
    }

    @ModifyExpressionValue(
            method = {"hasChunk", "getChunkFutureMainThread"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ChunkPos;toLong()J"))
    private long exotic_worlds$foldPosKey(long chunkKey) {
        return this.exotic_worlds$bound.getFold().foldChunkKey(chunkKey);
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
            method = "tickChunks()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/NaturalSpawner;createState(ILjava/lang/Iterable;Lnet/minecraft/world/level/NaturalSpawner$ChunkGetter;Lnet/minecraft/world/level/LocalMobCapCalculator;)Lnet/minecraft/world/level/NaturalSpawner$SpawnState;"))
    private NaturalSpawner.SpawnState exotic_worlds$bindSpawnPotentialToLevel(NaturalSpawner.SpawnState spawnState) {
        ((FoldHolder) spawnState.spawnPotential).exotic_worlds$setFold(this.exotic_worlds$bound.getFold());
        return spawnState;
    }
}
