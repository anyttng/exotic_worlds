package com.exoticworlds.shape.cuboid.stretch.client;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;

public final class StretchedFrustum extends Frustum {
    private final StretchFrame frame;

    private StretchedFrustum(Frustum frustum, StretchFrame frame) {
        super(frustum);
        this.frame = frame;
    }

    public static Frustum whileStretched(Frustum frustum) {
        StretchFrame frame = CuboidStretch.getFrame();
        return frame == null ? frustum : new StretchedFrustum(frustum, frame);
    }

    @Override
    public boolean isVisible(AABB box) {
        return super.isVisible(this.frame.drawnBox(box));
    }
}
