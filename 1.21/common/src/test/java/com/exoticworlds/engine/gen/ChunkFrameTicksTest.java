package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickContainerAccess;
import net.minecraft.world.ticks.TickPriority;

class ChunkFrameTicksTest {
    private static final String TYPE = "falling_block";
    private static final int CHUNK_SHIFT_BLOCKS = 320;
    private static final BlockPos READER_POS = new BlockPos(-3, 64, 5);
    private static final BlockPos CHUNK_POS = READER_POS.east(CHUNK_SHIFT_BLOCKS);
    private static final ScheduledTick<String> TICK = new ScheduledTick<>(TYPE, READER_POS, 42L, TickPriority.HIGH, 7L);

    @Test
    void aTickGoesToTheChunkItsReaderNameFindsInThatChunksFrame() {
        RecordingContainer container = new RecordingContainer();
        List<BlockPos> asked = new ArrayList<>();
        ticks(container, asked, CHUNK_SHIFT_BLOCKS).schedule(TICK);

        assertEquals(List.of(READER_POS), asked);
        assertEquals(1, container.scheduled.size());
        ScheduledTick<String> stored = container.scheduled.getFirst();
        assertEquals(CHUNK_POS, stored.pos());
        assertEquals(TICK.type(), stored.type());
        assertEquals(TICK.triggerTick(), stored.triggerTick());
        assertEquals(TICK.priority(), stored.priority());
        assertEquals(TICK.subTickOrder(), stored.subTickOrder());
    }

    @Test
    void aTickTheChunkFrameLeavesInPlaceReachesTheContainerAsGiven() {
        RecordingContainer container = new RecordingContainer();
        ticks(container, new ArrayList<>(), 0).schedule(TICK);

        assertSame(TICK, container.scheduled.getFirst());
    }

    @Test
    void aTickQueryFindsTheChunkByItsReaderNameAndAsksItInItsFrame() {
        RecordingContainer container = new RecordingContainer();
        List<BlockPos> asked = new ArrayList<>();
        assertTrue(ticks(container, asked, CHUNK_SHIFT_BLOCKS).hasScheduledTick(READER_POS, TYPE));

        assertEquals(List.of(READER_POS), asked);
        assertEquals(List.of(CHUNK_POS), container.queried);
    }

    private static ChunkFrameTicks<String, RecordingContainer> ticks(RecordingContainer container,
            List<BlockPos> asked, int chunkShiftBlocks) {
        return new ChunkFrameTicks<>(new VanillaTicks(), pos -> {
            asked.add(pos);
            return container;
        }, chunk -> chunk, (chunk, pos) -> pos.east(chunkShiftBlocks));
    }

    private static final class RecordingContainer implements TickContainerAccess<String> {
        private final List<ScheduledTick<String>> scheduled = new ArrayList<>();
        private final List<BlockPos> queried = new ArrayList<>();

        @Override
        public void schedule(ScheduledTick<String> tick) {
            this.scheduled.add(tick);
        }

        @Override
        public boolean hasScheduledTick(BlockPos pos, String type) {
            this.queried.add(pos);
            return true;
        }

        @Override
        public int count() {
            return this.scheduled.size();
        }
    }

    private static final class VanillaTicks implements LevelTickAccess<String> {
        @Override
        public void schedule(ScheduledTick<String> tick) {
            throw new AssertionError("The region's own tick access must not be asked to schedule.");
        }

        @Override
        public boolean hasScheduledTick(BlockPos pos, String type) {
            throw new AssertionError("The region's own tick access must not be asked for a scheduled tick.");
        }

        @Override
        public boolean willTickThisTick(BlockPos pos, String type) {
            return false;
        }

        @Override
        public int count() {
            return 0;
        }
    }
}
