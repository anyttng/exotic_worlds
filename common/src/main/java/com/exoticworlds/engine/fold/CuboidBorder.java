package com.exoticworlds.engine.fold;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public record CuboidBorder(WorldFold fold, double minX, double maxX, double minZ, double maxZ) implements SeamBorder {
    public static @Nullable CuboidBorder of(WorldBorder border) {
        WorldFold fold = ((FoldHolder) border).exotic_worlds$getFold();
        return fold.getCuboidAtlas() == null
                ? null
                : new CuboidBorder(fold, border.getMinX(), border.getMaxX(), border.getMinZ(), border.getMaxZ());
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

    private static double clampInset(double coord, double min, double max) {
        return coord < min ? min : Math.min(coord, max - WorldBorders.CLAMP_INSET_BLOCKS);
    }

    public VoxelShape wallAround(double x, double z) {
        AABB box = seatedFor(x, z);
        return Shapes.join(Shapes.INFINITY, Shapes.box(
                Math.floor(box.minX), Double.NEGATIVE_INFINITY, Math.floor(box.minZ),
                Math.ceil(box.maxX), Double.POSITIVE_INFINITY, Math.ceil(box.maxZ)),
                BooleanOp.ONLY_FIRST);
    }

    private AABB seatedFor(double x, double z) {
        AABB border = new AABB(this.minX, 0.0, this.minZ, this.maxX, 0.0, this.maxZ);
        return this.fold.nearestCopyOriented(new Vec3(x, 0.0, z), border).value();
    }
}
