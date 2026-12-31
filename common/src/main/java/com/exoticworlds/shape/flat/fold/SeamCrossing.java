package com.exoticworlds.shape.flat.fold;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

final class SeamCrossing {
    static boolean isCrossing(WrapDomain x, WrapDomain z, AABB box) {
        return !x.isSpanInside(box.minX, box.maxX) || !z.isSpanInside(box.minZ, box.maxZ);
    }

    static boolean isCrossing(WrapDomain x, WrapDomain z, BoundingBox region) {
        return x.isOver(region.minX()) || x.isOver(region.maxX())
                || z.isOver(region.minZ()) || z.isOver(region.maxZ());
    }

    private SeamCrossing() {
    }
}
