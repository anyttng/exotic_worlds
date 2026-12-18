package com.exoticworlds.compat.wover.ambertation.mixin;

import de.ambertation.wover.generator.api.biomesource.WoverBiomePicker;
import de.ambertation.wover.generator.impl.map.hex.HexBiomeMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.compat.worldgen.FoldCompression;
import com.exoticworlds.compat.wover.HexLapMap;
import com.exoticworlds.compat.wover.LapMap;
import com.exoticworlds.compat.wover.LapMapHolder;
import com.exoticworlds.compat.wover.LapMapMemo;
import com.exoticworlds.compat.wover.ambertation.PickableBiomeTraits;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(HexBiomeMap.class)
public class HexBiomeMapMixin implements LapMapHolder<WoverBiomePicker.PickableBiome> {
    @Shadow
    @Final
    private WoverBiomePicker picker;

    @Shadow
    @Final
    private float scale;

    @Shadow
    @Final
    private int seed;

    @Unique
    private final LapMapMemo<WoverBiomePicker.PickableBiome> exotic_worlds$lapMaps = new LapMapMemo<>();

    @WrapOperation(
            method = "getBiome",
            at = @At(value = "INVOKE",
                    target = "Lde/ambertation/wover/generator/impl/map/hex/HexBiomeMap;getRawBiome(DD)"
                            + "Lde/ambertation/wover/generator/api/biomesource/WoverBiomePicker$PickableBiome;"))
    private WoverBiomePicker.PickableBiome exotic_worlds$compactEdgeRing(HexBiomeMap map, double ringX, double ringZ,
            Operation<WoverBiomePicker.PickableBiome> original, double x, double y, double z) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        if (fold == null) {
            return original.call(map, ringX, ringZ);
        }

        LapMap<WoverBiomePicker.PickableBiome> lapMap = exotic_worlds$lapMap(fold);
        return original.call(map, lapMap.toCompactRing(x, ringX), lapMap.toCompactRing(z, ringZ));
    }

    @Inject(method = "getRawBiome", at = @At("HEAD"), cancellable = true)
    private void exotic_worlds$lapBiome(double x, double z,
            CallbackInfoReturnable<WoverBiomePicker.PickableBiome> cir) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        if (fold != null) {
            cir.setReturnValue(exotic_worlds$lapMap(fold).biomeAt(x, z));
        }
    }

    @Override
    public LapMap<WoverBiomePicker.PickableBiome> exotic_worlds$lapMap(WorldFold fold) {
        LapMap<WoverBiomePicker.PickableBiome> lapMap = this.exotic_worlds$lapMaps.getCovering(fold);
        return lapMap != null ? lapMap : this.exotic_worlds$lapMaps.keep(
                new HexLapMap<>(fold, this.scale, FoldCompression.of(fold), this.seed,
                        PickableBiomeTraits.toLapPicker(this.picker)));
    }
}
