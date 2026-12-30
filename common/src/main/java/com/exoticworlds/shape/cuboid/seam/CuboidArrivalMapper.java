package com.exoticworlds.shape.cuboid.seam;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ArrivalMapper;

import net.minecraft.world.phys.Vec3;

public record CuboidArrivalMapper() implements ArrivalMapper {
    @Override
    public Vec3 map(WorldFold source, Vec3 position, double declaredScale) {
        throw new IllegalStateException("A cuboid has no period");
    }
}
