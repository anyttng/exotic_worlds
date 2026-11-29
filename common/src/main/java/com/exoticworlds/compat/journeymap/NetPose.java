package com.exoticworlds.compat.journeymap;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.engine.client.HeldChunkSeats;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

public final class NetPose {
    private static final double CHUNK_BLOCKS = CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    private static final double DEGREES_PER_RADIAN = 180.0 / Math.PI;

    public static Vec3 position(Vec3 client) {
        HeldChunkSeats.@Nullable Seat seat = seatUnder(client);
        if (seat == null) {
            return client;
        }

        return turnedInto(seat, client);
    }

    public static BlockPos blockPosition(BlockPos client) {
        return BlockPos.containing(position(Vec3.atCenterOf(client)));
    }

    public static float yaw(Vec3 client, float yaw) {
        HeldChunkSeats.@Nullable Seat seat = seatUnder(client);
        return seat == null ? yaw : turnedYaw(seat.toCanonical(), yaw);
    }

    public static float cameraYaw(float yaw) {
        return yaw(Minecraft.getInstance().gameRenderer.mainCamera().position(), yaw);
    }

    public static double playerX(double clientX) {
        Player player = Minecraft.getInstance().player;
        return player == null ? clientX : position(player.position()).x;
    }

    public static double playerZ(double clientZ) {
        Player player = Minecraft.getInstance().player;
        return player == null ? clientZ : position(player.position()).z;
    }

    public static double entityX(Entity entity, double clientX) {
        return isServerRadar(entity) ? clientX : position(entity.position()).x;
    }

    public static double entityZ(Entity entity, double clientZ) {
        return isServerRadar(entity) ? clientZ : position(entity.position()).z;
    }

    public static Vec3 entityPosition(Entity entity, Vec3 client) {
        return isServerRadar(entity) ? client : position(client);
    }

    public static float entityYaw(Entity entity, float yaw) {
        return isServerRadar(entity) ? yaw : yaw(entity.position(), yaw);
    }

    private static boolean isServerRadar(Entity entity) {
        return entity.level().getEntity(entity.getId()) != entity;
    }

    static Vec3 turnedInto(HeldChunkSeats.Seat seat, Vec3 client) {
        int chunkX = SectionPos.blockToSectionCoord(Mth.floor(client.x));
        int chunkZ = SectionPos.blockToSectionCoord(Mth.floor(client.z));
        double localX = client.x - SectionPos.sectionToBlockCoord(chunkX);
        double localZ = client.z - SectionPos.sectionToBlockCoord(chunkZ);
        FoldOrientation toCanonical = seat.toCanonical();
        double sourceX = toCanonical.isSwappingAxes() ? localZ : localX;
        double sourceZ = toCanonical.isSwappingAxes() ? localX : localZ;
        double canonicalX = toCanonical.isXFlipped() ? CHUNK_BLOCKS - sourceX : sourceX;
        double canonicalZ = toCanonical.isZFlipped() ? CHUNK_BLOCKS - sourceZ : sourceZ;
        return new Vec3(SectionPos.sectionToBlockCoord(seat.canonical().x()) + canonicalX, client.y,
                SectionPos.sectionToBlockCoord(seat.canonical().z()) + canonicalZ);
    }

    static float turnedYaw(FoldOrientation toCanonical, float yaw) {
        if (toCanonical.isIdentity()) {
            return yaw;
        }

        double radians = Math.toRadians(yaw);
        Vec3 look = toCanonical.applyToDelta(new Vec3(-Math.sin(radians), 0.0, Math.cos(radians)));
        return (float) (Math.atan2(-look.x, look.z) * DEGREES_PER_RADIAN);
    }

    private static HeldChunkSeats.@Nullable Seat seatUnder(Vec3 client) {
        ClientLevel level = Minecraft.getInstance().level;
        WorldFold fold = level == null ? null : ClientFolds.of(level);
        if (level == null || !WorldCopies.isDrawnOnce(fold)) {
            return null;
        }

        ChunkPos chunk = ChunkPos.containing(BlockPos.containing(client));
        ChunkAccess held = level.getChunkSource().getChunk(chunk.x(), chunk.z(), ChunkStatus.FULL, false);
        Object exact = held != null && held.getPos().equals(chunk) ? held : null;
        return HeldChunkSeats.client().seatOf(level, fold, exact, chunk);
    }

    private NetPose() {
    }
}
