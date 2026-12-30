package com.exoticworlds.engine.noise;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.level.levelgen.DensityFunction;

public final class DensityChildren {
    public static List<DensityFunction> of(DensityFunction node) {
        List<DensityFunction> children = new ArrayList<>();
        node.mapChildren(child -> {
            children.add(child);
            return child;
        });

        return children;
    }

    private DensityChildren() {
    }
}
