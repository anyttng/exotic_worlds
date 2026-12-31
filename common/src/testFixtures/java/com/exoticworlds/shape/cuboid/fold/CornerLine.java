package com.exoticworlds.shape.cuboid.fold;

import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public record CornerLine(Vec3 vertex, Vec3 player, ChunkPos anchor, ChunkPos cut, ChunkPos turnedSeat,
        ChunkPos control) {
    private static final double PLAYER_ANGLE_DEGREES = 60.0;
    private static final double PLAYER_RADIUS_BLOCKS = 24.0;
    private static final double OPPOSITE_DEGREES = 135.0;
    private static final double CUT_RADIUS_BLOCKS = 32.0;
    private static final double CONTROL_ANGLE_DEGREES = -10.0;
    private static final double CONTROL_RADIUS_BLOCKS = 40.0;
    private static final double CHUNK_CENTER_BLOCKS = 8.0;

    public static CornerLine besideTheFrontVertex(CuboidAtlas atlas) {
        CuboidFace front = CuboidFixtures.face(atlas, CuboidFace.Side.FRONT);
        Vec3 vertex = new Vec3(front.minBlockX(), CuboidFixtures.BLOCK_Y, front.minBlockZ());
        Vec3 player = polar(vertex, PLAYER_ANGLE_DEGREES, PLAYER_RADIUS_BLOCKS);
        ChunkPos anchor = chunkOf(player);
        double anchorDegrees = Math.toDegrees(Math.atan2(centerOf(ChunkPositions.getZ(anchor)) - vertex.z,
                centerOf(ChunkPositions.getX(anchor)) - vertex.x));
        ChunkPos cut = chunkOf(polar(vertex, anchorDegrees - OPPOSITE_DEGREES, CUT_RADIUS_BLOCKS));
        double dx = centerOf(ChunkPositions.getX(cut)) - vertex.x;
        double dz = centerOf(ChunkPositions.getZ(cut)) - vertex.z;
        ChunkPos turnedSeat = chunkOf(new Vec3(vertex.x + dz, vertex.y, vertex.z - dx));
        ChunkPos control = chunkOf(polar(vertex, CONTROL_ANGLE_DEGREES, CONTROL_RADIUS_BLOCKS));
        return new CornerLine(vertex, player, anchor, cut, turnedSeat, control);
    }

    private static Vec3 polar(Vec3 vertex, double degrees, double radiusBlocks) {
        double radians = Math.toRadians(degrees);
        return new Vec3(vertex.x + radiusBlocks * Math.cos(radians), vertex.y, vertex.z + radiusBlocks * Math.sin(radians));
    }

    private static ChunkPos chunkOf(Vec3 point) {
        return ChunkPositions.containing(BlockPos.containing(point));
    }

    private static double centerOf(int chunkCoord) {
        return SectionPos.sectionToBlockCoord(chunkCoord) + CHUNK_CENTER_BLOCKS;
    }
}
