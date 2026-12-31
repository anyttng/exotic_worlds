package com.exoticworlds.accessors;

import net.minecraft.world.phys.shapes.VoxelShape;

public interface BorderWallOrienter {
    VoxelShape exotic_worlds$orientWall(VoxelShape wall, double x, double z);
}
