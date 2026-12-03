package com.exoticworlds.accessors;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.cuboid.CuboidOctaves;

public interface CuboidOctavesHolder {
    CuboidOctaves exotic_worlds$cuboidOctaves(Context context, CuboidAtlas atlas);
}
