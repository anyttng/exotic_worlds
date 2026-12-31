package com.exoticworlds.shape.feature.floatingcrumbs;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.NbtReads;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

public final class TerrainMasks {
    private static final int WINDOW_CONSUMERS = 9;

    private static final String MASK_KEY = "mask";

    private static final String REMAINING_KEY = "remaining";

    private record Held(TerrainMask mask, AtomicInteger remaining) {
    }

    private final Map<Long, Held> held = new ConcurrentHashMap<>();

    public void put(ChunkPos pos, TerrainMask mask) {
        this.held.put(ChunkPositions.pack(pos), new Held(mask, new AtomicInteger(WINDOW_CONSUMERS)));
    }

    @Nullable TerrainMask getMask(long key) {
        Held found = this.held.get(key);
        return found != null ? found.mask() : null;
    }

    boolean tryConsume(long key) {
        Held found = this.held.get(key);
        if (found == null) {
            return false;
        }

        if (found.remaining().decrementAndGet() <= 0) {
            this.held.remove(key);
        }

        return true;
    }

    @Nullable CompoundTag getSaved(ChunkPos pos) {
        Held found = this.held.get(ChunkPositions.pack(pos));
        if (found == null) {
            return null;
        }

        CompoundTag tag = new CompoundTag();
        tag.put(MASK_KEY, found.mask().save());
        tag.putInt(REMAINING_KEY, found.remaining().get());
        return tag;
    }

    @Nullable TerrainMask restore(ChunkPos pos, CompoundTag tag, int minY, int heightBlocks,
            @Nullable WorldFold turning) {
        int remaining = NbtReads.getInt(tag, REMAINING_KEY, 0);
        CompoundTag stored = NbtReads.getCompound(tag, MASK_KEY);
        TerrainMask mask = stored != null ? TerrainMask.load(stored, pos, minY, heightBlocks, turning) : null;
        if (mask == null || remaining <= 0) {
            return null;
        }

        this.held.put(ChunkPositions.pack(pos), new Held(mask, new AtomicInteger(remaining)));
        return mask;
    }

    void release(ChunkPos pos) {
        this.held.remove(ChunkPositions.pack(pos));
    }
}
