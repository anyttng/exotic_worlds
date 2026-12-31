package com.exoticworlds.compat.loconautics;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.lycoris.loconautics.trainphysics.rail.RailCarriage;

import net.minecraft.world.phys.Vec3;

public interface AnchoredRail {
    void exotic_worlds$anchorToBody(UUID bodyId, @Nullable RailCarriage carRail);

    void exotic_worlds$anchorToPoint(Vec3 point);
}
