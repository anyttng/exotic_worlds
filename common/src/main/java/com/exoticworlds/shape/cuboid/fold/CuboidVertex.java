package com.exoticworlds.shape.cuboid.fold;

import java.util.List;

public record CuboidVertex(CuboidFace.BoxVector point, List<CuboidFace.Side> faces) {
}
