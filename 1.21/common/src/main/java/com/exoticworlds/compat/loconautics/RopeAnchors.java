package com.exoticworlds.compat.loconautics;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.world.level.Level;

public final class RopeAnchors {
    public static Vector3d seatBeside(@Nullable Level level, Vector3dc anchor, Vector3d point) {
        WorldFold fold = WorldLoopAttachments.getWrappedFoldOfReader(level);
        return fold == null ? point : JomlVectors.seat(fold, JomlVectors.read(anchor), point);
    }

    private RopeAnchors() {
    }
}
