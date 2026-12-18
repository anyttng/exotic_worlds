package com.exoticworlds.compat.ultraterraforged;

import com.exoticworlds.compat.worldgen.terraforged.RiverReach;

public final class UltraTerraForgedRiverReach {
    private static final float CARVE_MARGIN = 443.0F;

    public static final RiverReach INSTANCE = new RiverReach(CARVE_MARGIN);

    private UltraTerraForgedRiverReach() {
    }
}
