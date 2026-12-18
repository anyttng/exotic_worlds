package com.exoticworlds.compat.wover.ambertation;

import de.ambertation.wover.generator.api.biomesource.WoverBiomePicker;
import de.ambertation.wover.generator.api.biomesource.WoverBiomePicker.PickableBiome;

import com.exoticworlds.compat.wover.LapPicker;

public final class PickableBiomeTraits {
    public static LapPicker<PickableBiome> toLapPicker(WoverBiomePicker picker) {
        return new LapPicker<>(picker::getBiome, PickableBiome::getSubBiome);
    }

    public static boolean isVertical(PickableBiome biome) {
        return biome.isVertical;
    }

    private PickableBiomeTraits() {
    }
}
