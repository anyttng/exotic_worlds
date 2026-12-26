package com.exoticworlds.core.option;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.world.CarriedShape;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.feature.compactbiomes.ClimateScale;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;
import com.exoticworlds.shape.feature.guaranteedland.GuaranteedLand;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

class ShapeOptionsTest {
    private static final List<String> PREFIXES = List.of(CarriedShape.NO_KEY_PREFIX, ExoticWorlds.MODID + ":");

    private static final ShapeOptions CHOSEN = ShapeOptions.DEFAULT
            .with(CompactBiomes.FEATURE.getOption(), ClimateScale.OFF)
            .with(GuaranteedLand.FEATURE.getOption(), true);

    @BeforeAll
    static void registerOptions() {
        StartupRegistrations.options();
    }

    @Test
    void theCodecReadsBackWhatItWroteUnderEveryPrefix() {
        for (String prefix : PREFIXES) {
            for (ShapeOptions options : List.of(ShapeOptions.DEFAULT, CHOSEN)) {
                JsonElement written = ShapeOptions.mapCodec(prefix).codec()
                        .encodeStart(JsonOps.INSTANCE, options).getOrThrow();

                assertEquals(options, ShapeOptions.mapCodec(prefix).codec().parse(JsonOps.INSTANCE, written).getOrThrow(),
                        prefix);
            }
        }
    }

    @Test
    void aValueSetBackToItsDefaultLeavesNoTrace() {
        ShapeOptions returned = CHOSEN
                .with(CompactBiomes.FEATURE.getOption(), CompactBiomes.FEATURE.getOption().defaultValue())
                .with(GuaranteedLand.FEATURE.getOption(), GuaranteedLand.FEATURE.getOption().defaultValue());

        assertEquals(ShapeOptions.DEFAULT, returned);
    }
}
