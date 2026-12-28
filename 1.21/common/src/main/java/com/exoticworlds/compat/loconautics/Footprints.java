package com.exoticworlds.compat.loconautics;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.lycoris.loconautics.trainphysics.spacing.Footprint;

import net.minecraft.world.phys.Vec3;

public final class Footprints {
    public static @Nullable WorldFold getWrappedFold(Footprint footprint) {
        return WorldLoopAttachments.getWrappedFold(footprint.level());
    }

    public static Vec3 getCenter(Footprint footprint) {
        return new Vec3(footprint.x(), footprint.y(), footprint.z());
    }

    public static Footprint nearestCopy(Footprint anchor, Footprint target) {
        WorldFold fold = getWrappedFold(anchor);
        if (fold == null) {
            return target;
        }

        Vec3 raw = getCenter(target);
        Vec3 near = fold.nearestCopy(getCenter(anchor), raw);
        return near.equals(raw)
                ? target
                : new Footprint(target.train(), target.level(), near.x, near.y, near.z, target.ax(), target.az(),
                        target.halfLength(), target.halfWidth(), target.height());
    }

    private Footprints() {
    }
}
