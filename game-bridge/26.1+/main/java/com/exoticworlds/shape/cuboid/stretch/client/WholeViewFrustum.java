package com.exoticworlds.shape.cuboid.stretch.client;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import org.joml.FrustumIntersection;

public final class WholeViewFrustum extends Frustum {
    private WholeViewFrustum(Frustum frustum) {
        super(frustum);
    }

    public static Frustum whileStretched(Frustum frustum) {
        return CuboidStretch.isActive() ? new WholeViewFrustum(frustum) : frustum;
    }

    @Override
    public boolean isVisible(AABB box) {
        return true;
    }

    @Override
    public int cubeInFrustum(BoundingBox box) {
        return FrustumIntersection.INSIDE;
    }
}
