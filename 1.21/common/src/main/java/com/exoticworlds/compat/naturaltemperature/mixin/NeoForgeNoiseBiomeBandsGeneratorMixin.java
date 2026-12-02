package com.exoticworlds.compat.naturaltemperature.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.compat.naturaltemperature.BandNoises;

import com.naturaltemperature.NoiseBiomeBandsGenerator;

import net.minecraft.world.level.levelgen.synth.NormalNoise;

@Mixin(NoiseBiomeBandsGenerator.class)
public class NeoForgeNoiseBiomeBandsGeneratorMixin implements BandNoises {
    @Shadow
    @Final
    private NormalNoise largeNoise;

    @Shadow
    @Final
    private NormalNoise detailNoise;

    @Override
    public NormalNoise exotic_worlds$getLarge() {
        return this.largeNoise;
    }

    @Override
    public NormalNoise exotic_worlds$getDetail() {
        return this.detailNoise;
    }
}
