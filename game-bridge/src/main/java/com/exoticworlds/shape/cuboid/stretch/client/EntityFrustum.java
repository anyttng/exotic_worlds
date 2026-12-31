package com.exoticworlds.shape.cuboid.stretch.client;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EntityFrustum extends Frustum {
    private static final int CORNERS = 4;

    private final StretchFrame frame;

    EntityFrustum(Frustum frustum, StretchFrame frame) {
        super(frustum);
        this.frame = frame;
    }

    public static Frustum whileStretched(Frustum frustum) {
        StretchFrame frame = CuboidStretch.getFrame();
        return frame == null || frustum instanceof EntityFrustum ? frustum : frame.entityFrustum(frustum);
    }

    @Override
    public boolean isVisible(AABB box) {
        return super.isVisible(Double.isFinite(box.getSize()) ? drawnBox(box) : box);
    }

    private AABB drawnBox(AABB box) {
        Vec3 center = box.getCenter();
        DrawnPlace place = this.frame.placeAt(center.x, center.z);
        Vec3 drawnCenter = place.toPicture(center);
        AABB drawn = new AABB(drawnCenter, drawnCenter);
        for (int corner = 0; corner < CORNERS; corner++) {
            Vec3 ground = new Vec3(corner % 2 == 0 ? box.minX : box.maxX, center.y, corner < 2 ? box.minZ : box.maxZ);
            Vec3 ofModel = place.toPicture(ground);
            Vec3 ofLinkEnd = this.frame.placeAt(ground.x, ground.z).toPicture(ground);
            drawn = drawn.minmax(new AABB(ofModel, ofLinkEnd));
        }

        return new AABB(drawn.minX, box.minY, drawn.minZ, drawn.maxX, box.maxY, drawn.maxZ);
    }
}
