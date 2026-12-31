package com.exoticworlds.compat.seedviewer;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;

import net.acenia.seedviewer.client.worldgen.NoiseMapType;

public interface FoldedNoiseSampler {
    WorldFold exotic_worlds$getFold();

    @Nullable FoldedSampleCache<Float> exotic_worlds$getCache(NoiseMapType type);
}
