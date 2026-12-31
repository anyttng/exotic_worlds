package com.exoticworlds.engine.fold;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface SeamBorder {
    boolean isInside(double x, double z, double marginBlocks);

    double distanceToEdgeBlocks(double x, double z);

    Vec3 clamped(double x, double y, double z);

    VoxelShape getWall();

    VoxelShape orientWall(VoxelShape wall, double x, double z);
}
