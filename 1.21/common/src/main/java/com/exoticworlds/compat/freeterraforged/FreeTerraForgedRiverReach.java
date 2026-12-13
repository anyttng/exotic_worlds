package com.exoticworlds.compat.freeterraforged;

import com.exoticworlds.compat.worldgen.terraforged.RiverReach;

public final class FreeTerraForgedRiverReach {
    private static final float CARVE_MARGIN = 1474.0F;

    public static final RiverReach INSTANCE = new RiverReach(CARVE_MARGIN);

    private FreeTerraForgedRiverReach() {
    }
}
