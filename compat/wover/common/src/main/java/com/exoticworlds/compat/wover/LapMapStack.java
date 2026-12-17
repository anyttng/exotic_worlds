package com.exoticworlds.compat.wover;

import java.util.List;
import java.util.function.Predicate;

import com.exoticworlds.core.fold.WorldFold;

public final class LapMapStack<T> {
    private final WorldFold fold;

    private final List<LapMap<T>> layers;

    private final Predicate<T> vertical;

    private final LapChunkCache<List<LapChunk<T>>> chunks;

    public LapMapStack(WorldFold fold, List<LapMap<T>> layers, Predicate<T> vertical) {
        this.fold = fold;
        this.layers = List.copyOf(layers);
        this.vertical = vertical;
        this.chunks = new LapChunkCache<>(() -> this.layers.getFirst().isBounded(), this::build);
        for (int index = 0; index < this.layers.size(); index++) {
            int layer = index;
            this.layers.get(index).shareChunks((kx, kz) -> getChunk(layer, kx, kz));
        }
    }

    public boolean isCovering(WorldFold fold) {
        return this.fold == fold;
    }

    LapChunk<T> getChunk(int layer, int kx, int kz) {
        return this.chunks.get(kx, kz).get(layer);
    }

    private List<LapChunk<T>> build(int kx, int kz) {
        List<LapChunk<T>> built = this.layers.stream().map(map -> map.buildChunk(kx, kz)).toList();
        copyVertical(built, this.vertical);
        return built;
    }

    static <T> void copyVertical(List<LapChunk<T>> chunks, Predicate<T> vertical) {
        LapChunk<T> first = chunks.getFirst();
        for (LapChunk<T> chunk : chunks) {
            if (chunk.getSideX() != first.getSideX() || chunk.getSideZ() != first.getSideZ()) {
                throw new IllegalStateException("The layers of one map stack laid different chunk grids");
            }
        }

        for (int x = 0; x < first.getSideX(); x++) {
            for (int z = 0; z < first.getSideZ(); z++) {
                T found = null;
                for (LapChunk<T> chunk : chunks) {
                    T biome = chunk.get(x, z);
                    if (vertical.test(biome)) {
                        found = biome;
                        break;
                    }
                }

                if (found != null) {
                    for (LapChunk<T> chunk : chunks) {
                        chunk.set(x, z, found);
                    }
                }
            }
        }
    }
}
