package com.exoticworlds.engine.seam;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class PlayerCameras {
    // A foreign @Accessor named getCamera replaces the vanilla method with the raw field, null until a camera is set.
    public static Entity getCamera(ServerPlayer player) {
        Entity camera = player.getCamera();
        return camera == null ? player : camera;
    }

    private PlayerCameras() {
    }
}
