package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.SeamCheckRunHolder;
import com.exoticworlds.accessors.SeamDetailsPendingHolder;
import com.exoticworlds.core.registry.RegistrationBoundary;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.gen.DimensionChoices;
import com.exoticworlds.engine.gen.SpawnSearch;
import com.exoticworlds.engine.gen.WorldShapeReport;
import com.exoticworlds.engine.level.CurrentServer;
import com.exoticworlds.engine.level.SeamRespawnData;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.check.SeamCheckRun;
import com.exoticworlds.engine.noise.check.SeamDetailsPending;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.ServerLevelData;

@Mixin(MinecraftServer.class)
public class MinecraftServerMixin implements SeamDetailsPendingHolder, SeamCheckRunHolder {
    @Unique
    private final SeamDetailsPending exotic_worlds$seamDetailsPending = new SeamDetailsPending();

    @Unique
    private final SeamCheckRun exotic_worlds$seamCheckRun = new SeamCheckRun();

    @Override
    public SeamDetailsPending exotic_worlds$getSeamDetailsPending() {
        return this.exotic_worlds$seamDetailsPending;
    }

    @Override
    public SeamCheckRun exotic_worlds$getSeamCheckRun() {
        return this.exotic_worlds$seamCheckRun;
    }

    @Inject(method = "runServer", at = @At("HEAD"))
    private void exotic_worlds$publishCurrentServer(CallbackInfo ci) {
        CurrentServer.set((MinecraftServer) (Object) this);
    }

    @Inject(method = "runServer", at = @At("RETURN"))
    private void exotic_worlds$clearCurrentServer(CallbackInfo ci) {
        CurrentServer.clear();
    }

    @Inject(method = "runServer", at = @At("HEAD"))
    private void exotic_worlds$closeRegistrationBoundary(CallbackInfo ci) {
        RegistrationBoundary.STARTUP.close();
    }

    @Inject(method = "createLevels", at = @At("HEAD"))
    private void exotic_worlds$recordFirstStartDimensions(CallbackInfo ci) {
        DimensionChoices.recordFirstStart((MinecraftServer) (Object) this);
    }

    @Inject(method = "createLevels", at = @At("TAIL"))
    private void exotic_worlds$logWorldShape(CallbackInfo ci) {
        for (WorldShapeReport.Line line : WorldShapeReport.lines((MinecraftServer) (Object) this)) {
            if (line.isBroken()) {
                ExoticWorlds.LOGGER.warn(line.text());
            } else {
                ExoticWorlds.LOGGER.info(line.text());
            }
        }
    }

    @WrapMethod(method = "setInitialSpawn")
    private static void exotic_worlds$spawnSearchFromTheSpawnPoint(ServerLevel level, ServerLevelData levelData,
            boolean shouldSpawnBonusChest, boolean isDebug, LevelLoadListener levelLoadListener, Operation<Void> original) {
        SpawnSearch.from(level.getChunkSource().getGenerator(),
                () -> original.call(level, levelData, shouldSpawnBonusChest, isDebug, levelLoadListener));
    }

    @WrapOperation(
            method = "setInitialSpawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos exotic_worlds$spawnSearchInBounds(Climate.Sampler sampler, Operation<BlockPos> original,
            @Local(argsOnly = true) ServerLevel level) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return original.call(sampler);
        }

        return fold.fold(GenerationFoldContext.withFold(fold, () -> SpawnSearch.overSurface(
                level.getChunkSource().getGenerator(), () -> original.call(sampler))));
    }

    @WrapOperation(
            method = "setInitialSpawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/PlayerSpawnFinder;getSpawnPosInChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ChunkPos;)Lnet/minecraft/core/BlockPos;"))
    private static @Nullable BlockPos exotic_worlds$searchWrappedChunk(ServerLevel level, ChunkPos chunkPos,
            Operation<@Nullable BlockPos> original, @Local(name = "spawnChunk") ChunkPos spawnChunk) {
        return original.call(level, WorldLoopAttachments.getFold(level).foldFrom(spawnChunk, chunkPos));
    }

    @WrapOperation(
            method = "setInitialSpawn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/ServerLevelData;setSpawn(Lnet/minecraft/world/level/storage/LevelData$RespawnData;)V"))
    private static void exotic_worlds$storeInitialSpawnInsideBounds(ServerLevelData levelData,
            LevelData.RespawnData respawnData, Operation<Void> original, @Local(argsOnly = true) ServerLevel level) {
        original.call(levelData, SeamRespawnData.insideBounds(level.getServer(), respawnData));
    }

    @ModifyVariable(method = "setRespawnData", at = @At("HEAD"), argsOnly = true)
    private LevelData.RespawnData exotic_worlds$storeWorldSpawnInsideBounds(LevelData.RespawnData respawnData) {
        return SeamRespawnData.insideBounds((MinecraftServer) (Object) this, respawnData);
    }
}
