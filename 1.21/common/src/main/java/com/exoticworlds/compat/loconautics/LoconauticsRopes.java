package com.exoticworlds.compat.loconautics;

import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.lycoris.loconautics.common.strand.AttachedRopePhysicsObject;
import com.lycoris.loconautics.common.strand.RopeManager;
import com.lycoris.loconautics.content.hose.rope.HoseRope;
import com.lycoris.loconautics.content.hose.rope.HoseRopeManager;
import com.lycoris.loconautics.content.steelcable.rope.SteelCableRope;
import com.lycoris.loconautics.content.steelcable.rope.SteelCableRopeManager;

import net.minecraft.server.level.ServerLevel;

final class LoconauticsRopes {
    static Collection<SteelCableRope> getCables(ServerLevel level) {
        return getRopes(SteelCableRopeManager.get(level));
    }

    static Collection<HoseRope> getHoses(ServerLevel level) {
        return getRopes(HoseRopeManager.get(level));
    }

    private static <R extends AttachedRopePhysicsObject> Collection<R> getRopes(@Nullable RopeManager<R> manager) {
        return manager == null ? List.of() : manager.all();
    }

    private LoconauticsRopes() {
    }
}
