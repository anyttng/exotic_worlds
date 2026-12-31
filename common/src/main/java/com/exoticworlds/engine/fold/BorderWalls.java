package com.exoticworlds.engine.fold;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BorderWalls {
    public static AABB toWholeBlocks(AABB box) {
        return new AABB(Math.floor(box.minX), box.minY, Math.floor(box.minZ),
                Math.ceil(box.maxX), box.maxY, Math.ceil(box.maxZ));
    }

    public static VoxelShape cut(VoxelShape wall, AABB wholeBlocks) {
        return Shapes.join(wall, Shapes.box(
                wholeBlocks.minX, Double.NEGATIVE_INFINITY, wholeBlocks.minZ,
                wholeBlocks.maxX, Double.POSITIVE_INFINITY, wholeBlocks.maxZ),
                BooleanOp.ONLY_FIRST);
    }

    private BorderWalls() {
    }
}
