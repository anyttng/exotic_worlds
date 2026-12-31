package com.exoticworlds.shape.cuboid.stretch.client;

import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;

public final class EntityDrawing {
    private static @Nullable DrawnPlace current;

    public static Quaternionf begin(EntityRenderDispatcher dispatcher, DrawnPlace place) {
        Quaternionf orientation = dispatcher.cameraOrientation();
        current = place;
        dispatcher.overrideCameraOrientation(StretchedEntities.cameraSeenFrom(place, orientation));
        return orientation;
    }

    public static void end(EntityRenderDispatcher dispatcher, Quaternionf orientation) {
        dispatcher.overrideCameraOrientation(orientation);
        current = null;
    }

    public static float cameraYaw(float yaw) {
        DrawnPlace place = current;
        return place == null ? yaw : StretchedEntities.cameraYawSeenFrom(place, yaw);
    }

    private EntityDrawing() {
    }
}
