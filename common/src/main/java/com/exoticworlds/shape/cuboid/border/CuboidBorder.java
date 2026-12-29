package com.exoticworlds.shape.cuboid.border;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.BorderWalls;
import com.exoticworlds.engine.fold.SeamBorder;
import com.exoticworlds.engine.fold.WorldBorders;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CuboidBorder implements SeamBorder {
    private final WorldFold fold;
    private final AABB border;
    private final Map<AABB, VoxelShape> wallsBySeat = new ConcurrentHashMap<>();

    public CuboidBorder(WorldFold fold, double minX, double maxX, double minZ, double maxZ) {
        this.fold = fold;
        this.border = new AABB(minX, 0.0, minZ, maxX, 0.0, maxZ);
    }

    @Override
    public boolean isInside(double x, double z, double marginBlocks) {
        AABB box = seatedFor(x, z);
        return x >= box.minX - marginBlocks && x < box.maxX + marginBlocks
                && z >= box.minZ - marginBlocks && z < box.maxZ + marginBlocks;
    }

    @Override
    public double distanceToEdgeBlocks(double x, double z) {
        AABB box = seatedFor(x, z);
        return Math.min(Math.min(x - box.minX, box.maxX - x), Math.min(z - box.minZ, box.maxZ - z));
    }

    @Override
    public Vec3 clamped(double x, double y, double z) {
        AABB box = seatedFor(x, z);
        return new Vec3(clampInset(x, box.minX, box.maxX), y, clampInset(z, box.minZ, box.maxZ));
    }

    @Override
    public VoxelShape getWall() {
        return wallAround((this.border.minX + this.border.maxX) / 2.0, (this.border.minZ + this.border.maxZ) / 2.0);
    }

    @Override
    public VoxelShape orientWall(VoxelShape wall, double x, double z) {
        return wallAround(x, z);
    }

    private static double clampInset(double coord, double min, double max) {
        return coord < min ? min : Math.min(coord, max - WorldBorders.CLAMP_INSET_BLOCKS);
    }

    private VoxelShape wallAround(double x, double z) {
        return this.wallsBySeat.computeIfAbsent(BorderWalls.toWholeBlocks(seatedFor(x, z)),
                seat -> BorderWalls.cut(Shapes.INFINITY, seat));
    }

    private AABB seatedFor(double x, double z) {
        return this.fold.nearestCopyOriented(new Vec3(x, 0.0, z), this.border).value();
    }
}
