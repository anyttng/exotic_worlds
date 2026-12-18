package com.exoticworlds.compat.ultraterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;

@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.noise.module.Warp", remap = false)
public abstract class WarpMixin {
    @WrapMethod(method = "compute")
    private float exotic_worlds$shiftBeforeWarp(float x, float z, int seed, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(x, z, seed);
        }

        return original.call(frame.shiftX(x, z), frame.shiftZ(z), seed);
    }
}
