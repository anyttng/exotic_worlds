package com.exoticworlds.shape.cuboid.stretch.client;

import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class StretchedEntities {
    public static @Nullable DrawnPlace placeOf(Entity entity, float partialTicks) {
        return CuboidStretch.isActive() ? placeAt(entity.getRootVehicle().getPosition(partialTicks)) : null;
    }

    public static @Nullable DrawnPlace placeAt(Vec3 ground) {
        StretchFrame frame = CuboidStretch.getFrame();
        return frame == null ? null : frame.placeAt(ground.x, ground.z);
    }

    public static Vec3 linkEnd(@Nullable DrawnPlace from, @Nullable DrawnPlace to, Vec3 end) {
        return from == null || to == null ? end : from.toGround(to.toPicture(end));
    }

    public static Quaternionf poseTurn(DrawnPlace place) {
        return new Quaternionf().rotationY((float) -place.rotation());
    }

    public static Quaternionf cameraSeenFrom(DrawnPlace place, Quaternionf orientation) {
        return new Quaternionf().rotationY((float) place.rotation()).mul(orientation);
    }

    public static float cameraYawSeenFrom(DrawnPlace place, float yaw) {
        return yaw - (float) Math.toDegrees(place.rotation());
    }

    private StretchedEntities() {
    }
}
