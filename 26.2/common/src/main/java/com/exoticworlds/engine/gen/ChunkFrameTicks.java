package com.exoticworlds.engine.gen;

import java.util.function.BiFunction;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickContainerAccess;

public final class ChunkFrameTicks<T, C> implements LevelTickAccess<T> {
    private final LevelTickAccess<T> ticks;
    private final Function<BlockPos, C> chunkAt;
    private final Function<C, TickContainerAccess<T>> containerOf;
    private final BiFunction<C, BlockPos, BlockPos> inChunkFrame;

    public ChunkFrameTicks(LevelTickAccess<T> ticks, Function<BlockPos, C> chunkAt,
            Function<C, TickContainerAccess<T>> containerOf, BiFunction<C, BlockPos, BlockPos> inChunkFrame) {
        this.ticks = ticks;
        this.chunkAt = chunkAt;
        this.containerOf = containerOf;
        this.inChunkFrame = inChunkFrame;
    }

    @Override
    public void schedule(ScheduledTick<T> tick) {
        C chunk = this.chunkAt.apply(tick.pos());
        BlockPos pos = this.inChunkFrame.apply(chunk, tick.pos());
        this.containerOf.apply(chunk).schedule(pos.equals(tick.pos())
                ? tick
                : new ScheduledTick<>(tick.type(), pos, tick.triggerTick(), tick.priority(), tick.subTickOrder()));
    }

    @Override
    public boolean hasScheduledTick(BlockPos pos, T type) {
        C chunk = this.chunkAt.apply(pos);
        return this.containerOf.apply(chunk).hasScheduledTick(this.inChunkFrame.apply(chunk, pos), type);
    }

    @Override
    public boolean willTickThisTick(BlockPos pos, T type) {
        return this.ticks.willTickThisTick(pos, type);
    }

    @Override
    public int count() {
        return this.ticks.count();
    }
}
