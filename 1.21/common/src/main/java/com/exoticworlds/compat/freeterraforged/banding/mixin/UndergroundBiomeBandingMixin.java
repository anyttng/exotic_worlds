package com.exoticworlds.compat.freeterraforged.banding.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.exoticworlds.compat.worldgen.terraforged.RtfClimateCompression;
import com.exoticworlds.compat.worldgen.terraforged.RtfEntry;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.compat.freeterraforged.banding.BandingLattice;

import etcodehome.freeterraforged.world.worldgen.biome.UndergroundBiomeBanding;

@Mixin(value = UndergroundBiomeBanding.class, remap = false)
public abstract class UndergroundBiomeBandingMixin {
    @Unique
    private static final String SAMPLE = "sample3d";

    @Unique
    private static final String CELL_HASH =
            "Letcodehome/freeterraforged/world/worldgen/biome/UndergroundBiomeBanding;cellHash(JIIIJ)J";

    @Unique
    private static final int BLOCK_X = 0;

    @Unique
    private static final int BLOCK_Z = 2;

    @Unique
    private static final int HORIZONTAL_SIZE = 3;

    @ModifyVariable(method = SAMPLE, at = @At("STORE"), name = "x")
    private static double exotic_worlds$latticeX(double x, @Local(argsOnly = true, ordinal = BLOCK_X) int blockX,
            @Local(argsOnly = true, ordinal = BLOCK_Z) int blockZ,
            @Local(argsOnly = true, ordinal = HORIZONTAL_SIZE) int horizontalSize) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        return frame == null
                ? x
                : BandingLattice.x(frame, RtfClimateCompression.of(RtfEntry.getGenerationFold()), blockX, blockZ,
                        horizontalSize);
    }

    @ModifyVariable(method = SAMPLE, at = @At("STORE"), name = "z")
    private static double exotic_worlds$latticeZ(double z, @Local(argsOnly = true, ordinal = BLOCK_Z) int blockZ,
            @Local(argsOnly = true, ordinal = HORIZONTAL_SIZE) int horizontalSize) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        return frame == null
                ? z
                : BandingLattice.z(frame, RtfClimateCompression.of(RtfEntry.getGenerationFold()), blockZ, horizontalSize);
    }

    @WrapOperation(method = SAMPLE, at = @At(value = "INVOKE", target = CELL_HASH))
    private static long exotic_worlds$foldedCell(long seed, int x, int y, int z, long salt, Operation<Long> original,
            @Local(argsOnly = true, ordinal = HORIZONTAL_SIZE) int horizontalSize) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(seed, x, y, z, salt);
        }

        double compression = RtfClimateCompression.of(RtfEntry.getGenerationFold());
        return original.call(seed, BandingLattice.foldX(frame, compression, x, z, horizontalSize), y,
                BandingLattice.foldZ(frame, compression, z, horizontalSize), salt);
    }
}
