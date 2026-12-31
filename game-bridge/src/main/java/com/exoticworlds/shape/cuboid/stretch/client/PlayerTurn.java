package com.exoticworlds.shape.cuboid.stretch.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class PlayerTurn {
    static void turn(LocalPlayer player, double radians) {
        Entity vehicle = player.getRootVehicle();
        if (vehicle != player && vehicle.getControllingPassenger() == player) {
            turnBody(vehicle, radians);
        }

        turnBody(player, radians);
        float degrees = (float) Math.toDegrees(radians);
        player.yBob += degrees;
        player.yBobO += degrees;
    }

    private static void turnBody(Entity entity, double radians) {
        float degrees = (float) Math.toDegrees(radians);
        entity.setYRot(entity.getYRot() + degrees);
        entity.yRotO += degrees;
        entity.setDeltaMovement(turned(entity.getDeltaMovement(), radians));
        if (entity instanceof LivingEntity living) {
            living.yHeadRot += degrees;
            living.yHeadRotO += degrees;
            living.yBodyRot += degrees;
            living.yBodyRotO += degrees;
        }
    }

    private static Vec3 turned(Vec3 movement, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(movement.x * cos - movement.z * sin, movement.y, movement.x * sin + movement.z * cos);
    }

    private PlayerTurn() {
    }
}
