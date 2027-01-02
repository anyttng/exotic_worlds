package com.exoticworlds.shape.cuboid.fold;

import com.exoticworlds.core.fold.transform.SeamTransform;

import net.minecraft.core.Direction;

public record CuboidEdge(CuboidFace.Side first, Direction firstSide, CuboidFace.Side second, Direction secondSide,
        SeamTransform transform) {
}
