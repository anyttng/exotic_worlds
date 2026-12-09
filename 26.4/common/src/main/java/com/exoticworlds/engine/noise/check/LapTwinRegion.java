package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.WorldGenTickAccess;

final class LapTwinRegion extends WorldGenRegion {
    private static final ChunkStep FEATURES_STEP = ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES);
    private static final Identifier REGION_RANDOM = Identifier.withDefaultNamespace("worldgen_region_random");

    private final ServerLevel level;
    private final LapTwinGrid grid;
    private final RandomSource random;
    private final WorldGenTickAccess<Block> blockTicks;
    private final WorldGenTickAccess<Fluid> fluidTicks;
    private final AtomicLong subTickCount = new AtomicLong();

    LapTwinRegion(ServerLevel level, RandomState randomState, ChunkPos seedChunk, ChunkAccess[] chunks,
            FeatureRecording recording) {
        super(level, LapTwinHolder.holdersOf(chunks), FEATURES_STEP, LapTwinGrid.centerOf(chunks));
        this.level = level;
        LapTwinGrid grid = new LapTwinGrid(level, chunks, recording);
        this.grid = grid;
        this.blockTicks = new WorldGenTickAccess<>(pos -> grid.getChunkFor(pos).getBlockTicks());
        this.fluidTicks = new WorldGenTickAccess<>(pos -> grid.getChunkFor(pos).getFluidTicks());
        this.random = randomState.getOrCreateRandomFactory(REGION_RANDOM).at(seedChunk.getWorldPosition());
    }

    @Override
    public long getSeed() {
        return this.level.getSeed();
    }

    @Override
    public boolean ensureCanWrite(BlockPos pos) {
        return this.grid.isWithinReach(pos);
    }

    @Override
    public boolean isWithinWriteZone(BlockPos pos) {
        return this.grid.isWithinReach(pos);
    }

    @Override
    public ServerLevel getLevel() {
        return this.level;
    }

    @Override
    public ChunkAccess getChunk(int chunkX, int chunkZ, ChunkStatus targetStatus, boolean loadOrGenerate) {
        return this.grid.takeChunk(chunkX, chunkZ);
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return this.grid.hasChunk(chunkX, chunkZ);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return this.grid.getBlockState(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.grid.getFluidState(pos);
    }

    @Override
    public int getHeight(Heightmap.Types type, int x, int z) {
        return this.grid.getHeight(type, x, z);
    }

    @Override
    public boolean anyHeightMatches(Heightmap.Types type, int minX, int minZ, int maxX, int maxZ, int requiredMinY,
            int requiredMaxY) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int height = this.grid.getHeight(type, x, z);
                if (height >= requiredMinY && height <= requiredMaxY) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public Holder<Biome> getBiome(int x, int y, int z) {
        ChunkAccess chunk = this.grid.getChunkAt(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        return chunk != null ? chunk.getBiome(x, y, z) : this.level.getUncachedBiome(x, y, z);
    }

    @Override
    public Holder<Biome> getUncachedBiome(int x, int y, int z) {
        return this.level.getUncachedBiome(x, y, z);
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return this.grid.getBlockEntity(pos);
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState blockState, @Block.UpdateFlags int updateFlags, int updateLimit) {
        return this.grid.trySetBlock(this, pos, blockState, updateFlags);
    }

    @Override
    public boolean destroyBlock(BlockPos pos, boolean dropResources, @Nullable Entity breaker, int updateLimit) {
        return this.grid.tryDestroyBlock(this, pos);
    }

    @Override
    public boolean removeBlock(BlockPos pos, boolean movedByPiston) {
        return this.grid.trySetBlock(this, pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    public boolean addFreshEntity(Entity entity) {
        return this.grid.tryAddEntity(entity);
    }

    @Override
    public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
        return predicate.test(this.getBlockState(pos));
    }

    @Override
    public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
        return predicate.test(this.getFluidState(pos));
    }

    @Override
    public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
        return new DifficultyInstance(this.level.getDifficulty(), this.level.getOverworldClockTime(), 0L,
                this.level.getMoonBrightness(pos));
    }

    @Override
    public RandomSource getRandom() {
        return this.random;
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return this.blockTicks;
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return this.fluidTicks;
    }

    @Override
    public long nextSubTickCount() {
        return this.subTickCount.getAndIncrement();
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.level.getLightEngine();
    }

    @Override
    public @Nullable Player getNearestPlayer(double x, double y, double z, double maxDist,
            @Nullable Predicate<Entity> predicate) {
        return null;
    }

    @Override
    public int getSkyDarken() {
        return 0;
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.level.getWorldBorder();
    }

    @Override
    public boolean isClientSide() {
        return false;
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.level.enabledFeatures();
    }

    @Override
    public LevelData getLevelData() {
        return this.level.getLevelData();
    }

    @Override
    public @Nullable MinecraftServer getServer() {
        return this.level.getServer();
    }

    @Override
    public ChunkSource getChunkSource() {
        return this.level.getChunkSource();
    }

    @Override
    public int getSeaLevel() {
        return this.level.getSeaLevel();
    }

    @Override
    public int getMinY() {
        return this.level.getMinY();
    }

    @Override
    public int getHeight() {
        return this.level.getHeight();
    }

    @Override
    public void playSound(@Nullable Entity except, BlockPos pos, SoundEvent sound, SoundSource source, float volume,
            float pitch) {
    }

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd) {
    }

    @Override
    public void levelEvent(@Nullable Entity source, @LevelEvent.Value int type, BlockPos pos, int data) {
    }

    @Override
    public void gameEvent(Holder<GameEvent> gameEvent, Vec3 position, GameEvent.Context context) {
    }

    @Override
    public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB bb,
            Predicate<? super T> selector) {
        return List.of();
    }

    @Override
    public List<Entity> getEntities(@Nullable Entity except, AABB bb, @Nullable Predicate<? super Entity> selector) {
        return List.of();
    }

    @Override
    public List<Player> players() {
        return List.of();
    }
}
