package com.exoticworlds.engine.mechanics;

import java.util.List;

import net.minecraft.world.phys.Vec3;

public interface LapMeter {
    List<LapGain> measure(Vec3 from, Vec3 step);
}
