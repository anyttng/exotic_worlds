package com.exoticworlds.core.world;

import java.util.List;

public final class NetherScales {
    public static final int DEFAULT = 8;

    public static int normalize(int scale, List<Integer> allowed) {
        int fallen = allowed.get(0);
        for (int candidate : allowed) {
            if (candidate > scale) {
                break;
            }

            fallen = candidate;
        }

        return fallen;
    }

    private NetherScales() {
    }
}
