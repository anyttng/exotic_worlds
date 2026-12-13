package com.exoticworlds.compat.ultraterraforged.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;

import com.pandaismyname1.ultraterraforged.world.worldgen.noise.module.Noise;

@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.noise.module.Frequency", remap = false)
public abstract class FrequencyMixin {
    @Shadow
    @Final
    private Noise xFreq;

    @Shadow
    @Final
    private Noise zFreq;

    // A coordinate multiplied by a varying factor has no lap left; only a constant factor carries the frame along.
    @WrapMethod(method = "compute")
    private float exotic_worlds$carryLap(float x, float z, int seed, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(x, z, seed);
        }

        boolean isConstant = this.xFreq.minValue() == this.xFreq.maxValue()
                && this.zFreq.minValue() == this.zFreq.maxValue();
        try (RtfLap.Frame.Scope scaled = isConstant
                ? frame.scale(this.xFreq.minValue(), this.zFreq.minValue())
                : frame.open()) {
            return original.call(x, z, seed);
        }
    }
}
