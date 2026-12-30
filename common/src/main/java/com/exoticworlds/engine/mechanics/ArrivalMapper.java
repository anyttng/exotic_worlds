package com.exoticworlds.engine.mechanics;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.phys.Vec3;

public interface ArrivalMapper {
    Vec3 map(WorldFold source, Vec3 position, double declaredScale);
}
