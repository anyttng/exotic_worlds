package com.exoticworlds.shape.feature.compactbiomes;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_AMPLITUDES;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_FIRST_OCTAVE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.CLIMATE_XZ_SCALE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SQUARE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.feature.noise.NoiseMoment;
import com.exoticworlds.core.gen.RouterField;
import com.exoticworlds.engine.noise.NoiseFeatures;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.NoiseStack;

class ClimateWarpDivisorTest {
    private static final double HORIZONTAL_SHARE = 0.0;

    private static final boolean CLIMATE_FIELD = true;

    @Test
    void aCompactedFieldWarpsAgainstItsOwnLattice() {
        double factor = ClimateCompression.factor(SQUARE, CLIMATE_FIELD, CLIMATE_AMPLITUDES,
                Math.pow(2.0, CLIMATE_FIRST_OCTAVE), CLIMATE_XZ_SCALE, HORIZONTAL_SHARE);

        assertTrue(factor > 1.0, "the fixture sits outside the compressed regime, so the case proves nothing");
        assertEquals(CLIMATE_XZ_SCALE * factor,
                NoiseFeatures.warpDivisor(List.of(CompactBiomes.FEATURE), new NoiseMoment(SQUARE, LevelStem.OVERWORLD,
                        CLIMATE_NOISE_DATA, Set.of(RouterField.TEMPERATURE), (NoiseStack) CLIMATE_NOISE_DATA.value().create(new LegacyRandomSource(1L)),
                        CLIMATE_XZ_SCALE, HORIZONTAL_SHARE)));
    }
}
