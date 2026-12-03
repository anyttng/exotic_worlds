package com.exoticworlds.compat.wover.ambertation;

import de.ambertation.wunderlib.math.MathHelper;

public final class WoverSeeds {
    private WoverSeeds() {
    }

    public static int positionSeed(int seed, int x, int y, int z) {
        return MathHelper.getSeed(seed, x, y, z);
    }
}
