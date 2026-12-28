package com.exoticworlds.compat.loconautics;

import java.util.UUID;

import com.lycoris.loconautics.common.strand.StrandKnotGrab;

public record HeldKnot(UUID player, int index, float range) {
    public void holdAgain(StrandKnotGrab grab) {
        grab.request(this.player, this.index, this.range);
    }
}
