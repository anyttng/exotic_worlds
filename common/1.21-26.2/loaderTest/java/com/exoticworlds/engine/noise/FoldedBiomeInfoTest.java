package com.exoticworlds.engine.noise;

import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.WORLDS;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.blockIn;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.biome.Biome;

class FoldedBiomeInfoTest {
    private static final int SAMPLES = 64;

    private static final double UNCARRIED_FACTOR = 1.0E-8;

    @Test
    @SuppressWarnings("removal")
    void aFactorPastTheSimplexBoundSamplesVanillaAtTheFoldedBlock() {
        Random random = new Random(SEED);
        for (PeriodicFold fold : WORLDS) {
            TranslationLattice lattice = fold.getBlockLattice();
            int xWidthBlocks = fold.getBlockLattice().getX().domainLength;
            int zWidthBlocks = fold.getBlockLattice().getZ().domainLength;
            for (int i = 0; i < SAMPLES; i++) {
                int x = blockIn(random, fold.getBlockLattice().getX());
                int z = blockIn(random, fold.getBlockLattice().getZ());
                for (int[] block : new int[][] {{x, z}, {x + xWidthBlocks, z}, {x, z + zWidthBlocks}}) {
                    double expected = Biome.BIOME_INFO_NOISE.getValue(
                            lattice.foldX(block[0], block[1]) / UNCARRIED_FACTOR,
                            lattice.foldZ(block[1]) / UNCARRIED_FACTOR, false);
                    double folded = GenerationFoldContext.withFold(fold,
                            () -> FoldedBiomeInfo.sample(GenerationFoldContext.getContext(), fold,
                                    UNCARRIED_FACTOR, block[0], block[1]));
                    assertEquals(expected, folded,
                            "biome info at the folded block in " + fold + " at (" + block[0] + ", " + block[1] + ")");
                }
            }
        }
    }
}
