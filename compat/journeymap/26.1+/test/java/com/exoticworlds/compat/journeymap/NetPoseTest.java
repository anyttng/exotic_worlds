package com.exoticworlds.compat.journeymap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.engine.client.HeldChunkSeats;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

class NetPoseTest {
    private static final int CHUNK_BLOCKS = 16;
    private static final ChunkPos CLIENT_CHUNK = new ChunkPos(-17, 4);
    private static final ChunkPos CANONICAL_CHUNK = new ChunkPos(5, -9);
    private static final double CLOSE = 1e-9;
    private static final float CLOSE_DEGREES = 1e-3F;

    @Test
    void theCenterOfEveryCellLandsOnTheCellTheChunkDataTurnsItTo() {
        for (FoldOrientation toCanonical : FoldOrientation.values()) {
            HeldChunkSeats.Seat seat = new HeldChunkSeats.Seat(CANONICAL_CHUNK, toCanonical);
            for (int localZ = 0; localZ < CHUNK_BLOCKS; localZ++) {
                for (int localX = 0; localX < CHUNK_BLOCKS; localX++) {
                    Vec3 net = NetPose.turnedInto(seat, new Vec3(CLIENT_CHUNK.getMinBlockX() + localX + 0.5, 70.0,
                            CLIENT_CHUNK.getMinBlockZ() + localZ + 0.5));

                    assertEquals(CANONICAL_CHUNK.getMinBlockX() + toCanonical.applyToLocalX(localX, localZ, CHUNK_BLOCKS)
                            + 0.5, net.x, CLOSE, toCanonical + " put cell " + localX + "," + localZ + " off its X");
                    assertEquals(CANONICAL_CHUNK.getMinBlockZ() + toCanonical.applyToLocalZ(localX, localZ, CHUNK_BLOCKS)
                            + 0.5, net.z, CLOSE, toCanonical + " put cell " + localX + "," + localZ + " off its Z");
                    assertEquals(70.0, net.y, CLOSE, "the height moved");
                }
            }
        }
    }

    @Test
    void theHeadingTurnsWithTheLookDirection() {
        for (FoldOrientation toCanonical : FoldOrientation.values()) {
            for (float yaw = -180.0F; yaw < 180.0F; yaw += 22.5F) {
                Vec3 turnedLook = toCanonical.applyToDelta(look(yaw));
                Vec3 headingLook = look(NetPose.turnedYaw(toCanonical, yaw));

                assertEquals(turnedLook.x, headingLook.x, CLOSE_DEGREES, toCanonical + " at " + yaw + " looks off on X");
                assertEquals(turnedLook.z, headingLook.z, CLOSE_DEGREES, toCanonical + " at " + yaw + " looks off on Z");
            }
        }
    }

    private static Vec3 look(float yaw) {
        double radians = Math.toRadians(yaw);
        return new Vec3(-Math.sin(radians), 0.0, Math.cos(radians));
    }
}
