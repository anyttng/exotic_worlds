package com.exoticworlds.shape.feature.floatingcrumbs;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

final class FluidSources {
    static FluidState sourceStateOf(Fluid type) {
        return type instanceof FlowingFluid flowing ? flowing.getSource().defaultFluidState() : type.defaultFluidState();
    }

    private FluidSources() {
    }
}
