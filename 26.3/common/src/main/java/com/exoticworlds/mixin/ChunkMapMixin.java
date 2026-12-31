package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.ChunkResender;
import com.exoticworlds.accessors.LevelBindable;
import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.accessors.SeamDriveScheduler;
import com.exoticworlds.accessors.TrackedEntityRefresher;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.core.feature.ChunkDataFeature;
import com.exoticworlds.core.feature.ShapeFeatures;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.exoticworlds.engine.gen.RouterBuild;
import com.exoticworlds.engine.gen.SeamDriveRequest;
import com.exoticworlds.engine.net.SeatSync;
import com.exoticworlds.engine.noise.FoldedCompileContexts;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.phys.Vec3;

@Mixin(ChunkMap.class)
public class ChunkMapMixin implements LevelHolder, ChunkResender, SeamDriveScheduler, TrackedEntityRefresher {
    @Unique
    private static final String exotic_worlds$SECTION_POS_OF_ENTITY =
            "Lnet/minecraft/core/SectionPos;of(Lnet/minecraft/world/level/entity/EntityAccess;)Lnet/minecraft/core/SectionPos;";

    @Unique
    private static final String exotic_worlds$IS_CHUNK_TRACKED =
            "Lnet/minecraft/server/level/ChunkMap;isChunkTracked(Lnet/minecraft/server/level/ServerPlayer;II)Z";

    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    private void updateChunkTracking(ServerPlayer player) {
        throw new AssertionError();
    }

    @Shadow
    private void applyChunkTrackingView(ServerPlayer player, ChunkTrackingView next) {
        throw new AssertionError();
    }

    @Shadow
    private void markChunkPendingToSend(ServerPlayer player, ChunkPos pos) {
        throw new AssertionError();
    }

    @Shadow
    private static void dropChunk(ServerPlayer player, ChunkPos pos) {
        throw new AssertionError();
    }

    @Shadow
    @Final
    private Long2ObjectLinkedOpenHashMap<ChunkHolder> pendingUnloads;

    @Shadow
    public @Nullable ChunkHolder getUpdatingChunkIfPresent(long key) {
        throw new AssertionError();
    }

    @Inject(method = "save(Lnet/minecraft/world/level/chunk/ChunkAccess;)Z", at = @At("RETURN"))
    private void exotic_worlds$releaseChunkData(ChunkAccess chunk, CallbackInfoReturnable<Boolean> callback) {
        long key = chunk.getPos().pack();
        if (this.getUpdatingChunkIfPresent(key) == null && !this.pendingUnloads.containsKey(key)) {
            for (ChunkDataFeature feature : ShapeFeatures.activeOn(this.level, ChunkDataFeature.class)) {
                feature.releaseData(this.level, chunk.getPos());
            }
        }
    }

    @Override
    public void exotic_worlds$dropTrackedChunks(ServerPlayer player) {
        this.applyChunkTrackingView(player, ChunkTrackingView.EMPTY);
    }

    @Override
    public void exotic_worlds$resendTrackedChunks(ServerPlayer player) {
        this.updateChunkTracking(player);
    }

    @Override
    public void exotic_worlds$dropChunks(ServerPlayer player, List<ChunkPos> chunks) {
        for (ChunkPos chunkPos : chunks) {
            dropChunk(player, chunkPos);
        }
    }

    @Override
    public void exotic_worlds$resendChunks(ServerPlayer player, List<ChunkPos> chunks) {
        for (ChunkPos chunkPos : chunks) {
            this.markChunkPendingToSend(player, chunkPos);
        }
    }

    @Inject(
            method = "applyChunkTrackingView",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getChunkTrackingView()Lnet/minecraft/server/level/ChunkTrackingView;",
                    ordinal = 0))
    private void exotic_worlds$reseatBeforeCacheCenter(CallbackInfo ci, @Local(argsOnly = true) ServerPlayer player,
            @Local(argsOnly = true) ChunkTrackingView next) {
        SeatSync.reseat(player, next);
    }

    @Override
    public void exotic_worlds$refreshTrackedEntities(ServerPlayer player) {
        if (WorldLoopAttachments.getWrappedFold(this.level) == null) {
            return;
        }

        ChunkMap chunkMap = (ChunkMap) (Object) this;
        for (ChunkMap.TrackedEntity tracked : chunkMap.entityMap.values()) {
            tracked.updatePlayer(player);
        }
    }

    @Inject(
            method = "setServerViewDistance",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ChunkMap;updateChunkTracking(Lnet/minecraft/server/level/ServerPlayer;)V",
                    shift = At.Shift.AFTER))
    private void exotic_worlds$refreshTrackingOnServerViewChange(int newViewDistanceChunks, CallbackInfo ci,
            @Local ServerPlayer player) {
        this.exotic_worlds$refreshTrackedEntities(player);
    }

    @Shadow
    public DistanceManager getDistanceManager() {
        throw new AssertionError();
    }

    @WrapOperation(
            method = "applyStep",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/StaticCache2D;get(II)Ljava/lang/Object;"))
    private Object exotic_worlds$stepRunsOnItsOwnHolder(
            StaticCache2D<GenerationChunkHolder> cache,
            int chunkX,
            int chunkZ,
            Operation<Object> original,
            @Local(argsOnly = true) GenerationChunkHolder chunkHolder) {
        if (WorldLoopAttachments.getWrappedFold(this.level) == null) {
            return original.call(cache, chunkX, chunkZ);
        }

        return chunkHolder;
    }

    @WrapOperation(
            method = "getChunkRangeFuture",
            at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_PACK))
    private long exotic_worlds$rangeOverPhysicalChunks(int chunkX, int chunkZ, Operation<Long> original,
            @Local(argsOnly = true) ChunkHolder centerChunk) {
        long folded = WorldLoopAttachments.getFold(this.level)
                .foldChunkKeyFrom(centerChunk.getPos().pack(), ChunkPos.pack(chunkX, chunkZ));
        return original.call(ChunkPos.getX(folded), ChunkPos.getZ(folded));
    }

    @Unique
    private final ConcurrentLinkedQueue<SeamDriveRequest> exotic_worlds$driveRequests = new ConcurrentLinkedQueue<>();

    @Override
    public void exotic_worlds$requestDrive(GenerationChunkHolder holder, ChunkStatus status) {
        if (WorldLoopAttachments.getWrappedFold(this.level) == null) {
            return;
        }

        this.exotic_worlds$driveRequests.add(new SeamDriveRequest(holder, status));
    }

    @ModifyVariable(method = "getVisibleChunkIfPresent", at = @At("HEAD"), argsOnly = true)
    private long exotic_worlds$foldVisibleChunkKey(long key) {
        return WorldLoopAttachments.getFold(this.level).foldChunkKey(key);
    }

    @SuppressWarnings("FutureReturnValueIgnored")
    @Inject(method = "runGenerationTasks", at = @At("HEAD"))
    private void exotic_worlds$driveWaitedOnHolders(CallbackInfo ci) {
        ChunkMap scheduler = (ChunkMap) (Object) this;
        SeamDriveRequest request;
        while ((request = this.exotic_worlds$driveRequests.poll()) != null) {
            request.holder().scheduleChunkGenerationTask(request.status(), scheduler);
        }
    }

    @Override
    public ServerLevel exotic_worlds$getLevel() {
        return this.level;
    }

    @Shadow
    @Final
    private TicketStorage ticketStorage;

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/RandomState;create("
                            + "Lnet/minecraft/core/HolderGetter;J"
                            + "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;)"
                            + "Lnet/minecraft/world/level/levelgen/RandomState;"))
    private RandomState exotic_worlds$bindRouterBuild(
            HolderGetter<NormalNoise> noises,
            long seed,
            NoiseGeneratorSettings settings,
            Operation<RandomState> original,
            @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) ChunkGenerator generator) {
        RouterBuild build = RouterBuild.of(generator, level.dimension(), settings);
        RandomState state = GenerationFoldContext.withRouterBuild(build.fold(), build.dimension(), build.features(),
                () -> original.call(noises, seed, build.settings()));
        FoldedCompileContexts.register(state);
        return state;
    }

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/RandomState;create("
                            + "Lnet/minecraft/core/HolderGetter;JZ"
                            + "Lnet/minecraft/world/level/block/state/BlockState;I"
                            + "Lnet/minecraft/world/level/levelgen/NoiseRouter;)"
                            + "Lnet/minecraft/world/level/levelgen/RandomState;"))
    private RandomState exotic_worlds$bindPlainRouterBuild(
            HolderGetter<NormalNoise> noises,
            long seed,
            boolean useLegacyRandom,
            BlockState defaultBlock,
            int seaLevel,
            NoiseRouter router,
            Operation<RandomState> original,
            @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) ChunkGenerator generator) {
        RandomState state = GenerationFoldContext.withRouterBuild(GeneratorShapes.getWrappedFold(generator),
                Registries.levelToLevelStem(level.dimension()),
                GeneratorShapes.activeFeatures(generator, level.dimension()),
                () -> original.call(noises, seed, useLegacyRandom, defaultBlock, seaLevel, router));
        FoldedCompileContexts.register(state);
        return state;
    }

    @ModifyExpressionValue(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState("
                            + "Lnet/minecraft/core/HolderLookup;"
                            + "Lnet/minecraft/world/level/levelgen/RandomState;J)"
                            + "Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private ChunkGeneratorStructureState exotic_worlds$stampStructureStateFold(ChunkGeneratorStructureState state,
            @Local(argsOnly = true) ChunkGenerator generator) {
        ((FoldHolder) (Object) state).exotic_worlds$setFold(GeneratorShapes.getFold(generator));
        return state;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void exotic_worlds$bindLevelToTickets(CallbackInfo ci) {
        ((LevelBindable) this.getDistanceManager()).exotic_worlds$bindLevel(this.level);
        ((LevelBindable) this.ticketStorage).exotic_worlds$bindLevel(this.level);
    }

    @WrapOperation(
            method = "updatePlayerStatus",
            at = @At(
                    value = "INVOKE",
                    target = exotic_worlds$SECTION_POS_OF_ENTITY))
    private SectionPos exotic_worlds$canonicalStatusSection(EntityAccess entity, Operation<SectionPos> original) {
        return exotic_worlds$canonical(original.call(entity));
    }

    @WrapOperation(
            method = "updatePlayerPos",
            at = @At(
                    value = "INVOKE",
                    target = exotic_worlds$SECTION_POS_OF_ENTITY))
    private SectionPos exotic_worlds$canonicalPosSection(EntityAccess entity, Operation<SectionPos> original) {
        return exotic_worlds$canonical(original.call(entity));
    }

    @WrapOperation(
            method = "move",
            at = @At(
                    value = "INVOKE",
                    target = exotic_worlds$SECTION_POS_OF_ENTITY))
    private SectionPos exotic_worlds$canonicalMoveSection(EntityAccess entity, Operation<SectionPos> original) {
        return exotic_worlds$canonical(original.call(entity));
    }

    @Unique
    private SectionPos exotic_worlds$canonical(SectionPos section) {
        return WorldLoopAttachments.getFold(this.level).fold(section);
    }

    @WrapOperation(
            method = "updateChunkTracking",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;chunkPosition()Lnet/minecraft/world/level/ChunkPos;"))
    private ChunkPos exotic_worlds$canonicalViewCenter(ServerPlayer player, Operation<ChunkPos> original) {
        return WorldLoopAttachments.getFold(this.level).fold(original.call(player));
    }

    @ModifyVariable(method = "applyChunkTrackingView", at = @At("HEAD"), argsOnly = true)
    private ChunkTrackingView exotic_worlds$wrapAppliedView(ChunkTrackingView next) {
        if (!(next instanceof ChunkTrackingView.Positioned positioned)) {
            return next;
        }

        WorldFold fold = WorldLoopAttachments.getFold(this.level);
        ChunkPos center = fold.fold(positioned.center());
        ChunkTrackingView view = center.equals(positioned.center())
                ? next
                : ChunkTrackingView.of(center, positioned.viewDistance());
        ((FoldHolder) (Object) view).exotic_worlds$setFold(fold);
        return view;
    }

    @Redirect(
            method = "isChunkTracked",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ChunkTrackingView;contains(II)Z"))
    private boolean exotic_worlds$trackPhysicalChunk(ChunkTrackingView view, int chunkX, int chunkZ) {
        long folded = WorldLoopAttachments.getFold(this.level).foldChunkKey(ChunkPos.pack(chunkX, chunkZ));
        return view.contains(ChunkPos.getX(folded), ChunkPos.getZ(folded));
    }

    @ModifyExpressionValue(method = "isChunkTracked", at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_PACK))
    private long exotic_worlds$pendingPhysicalChunk(long chunkKey) {
        return WorldLoopAttachments.getFold(this.level).foldChunkKey(chunkKey);
    }

    @ModifyArg(
            method = "isChunkOnTrackedBorder",
            at = @At(value = "INVOKE", target = exotic_worlds$IS_CHUNK_TRACKED, ordinal = 1),
            index = 1)
    private int exotic_worlds$borderNeighborXFromItsChunk(int neighborX,
            @Local(argsOnly = true, ordinal = 0) int chunkX,
            @Local(argsOnly = true, ordinal = 1) int chunkZ, @Local(ordinal = 3) int stepZ) {
        WorldFold fold = WorldLoopAttachments.getFold(this.level);
        return fold.isPreservingLocalIndices()
                ? neighborX
                : ChunkPos.getX(fold.foldChunkKeyFrom(
                        ChunkPos.pack(chunkX, chunkZ), ChunkPos.pack(neighborX, chunkZ + stepZ)));
    }

    @ModifyArg(
            method = "isChunkOnTrackedBorder",
            at = @At(value = "INVOKE", target = exotic_worlds$IS_CHUNK_TRACKED, ordinal = 1),
            index = 2)
    private int exotic_worlds$borderNeighborZFromItsChunk(int neighborZ,
            @Local(argsOnly = true, ordinal = 0) int chunkX,
            @Local(argsOnly = true, ordinal = 1) int chunkZ, @Local(ordinal = 2) int stepX) {
        WorldFold fold = WorldLoopAttachments.getFold(this.level);
        return fold.isPreservingLocalIndices()
                ? neighborZ
                : ChunkPos.getZ(fold.foldChunkKeyFrom(
                        ChunkPos.pack(chunkX, chunkZ), ChunkPos.pack(chunkX + stepX, neighborZ)));
    }

    @ModifyReturnValue(method = "getPlayerViewDistance", at = @At("RETURN"))
    private int exotic_worlds$clampLoopedViewDistance(int vanilla) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        return fold == null ? vanilla : fold.limitViewDistance(vanilla);
    }

    @WrapOperation(
            method = "playerIsCloseEnoughForSpawning",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;euclideanDistanceSquared(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/phys/Vec3;)D"))
    private double exotic_worlds$wrappedSpawnDistance(ChunkPos chunkPos, Vec3 pos, Operation<Double> original) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        if (fold == null) {
            return original.call(chunkPos, pos);
        }

        Vec3 chunkMiddle = new Vec3(chunkPos.getMiddleBlockX(), pos.y, chunkPos.getMiddleBlockZ());
        return original.call(chunkPos, fold.nearestCopy(chunkMiddle, pos));
    }

    @WrapOperation(
            method = "playerIsCloseEnoughTo",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO))
    private double exotic_worlds$wrappedPlayerDistance(Vec3 playerPos, Vec3 pos, Operation<Double> original) {
        return original.call(playerPos,
                NearestCopy.toward(WorldLoopAttachments.getWrappedFold(this.level), playerPos, pos));
    }
}
