package com.exoticworlds.shape.feature.floatingcrumbs;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

final class FluidSources {
    static FluidState sourceStateOf(Fluid type) {
        return type.defaultFluidState();
    }

    private FluidSources() {
    }
}
