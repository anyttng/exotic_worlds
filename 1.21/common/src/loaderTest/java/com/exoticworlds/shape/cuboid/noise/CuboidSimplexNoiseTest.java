package com.exoticworlds.shape.cuboid.noise;

import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.atlases;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.cuboidFold;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.mixin.SimplexNoiseAccessor;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

class CuboidSimplexNoiseTest {
    private static final long SEED = 0x0153EL;
    private static final int SAMPLES = 16;
    private static final List<Integer> OCTAVES = List.of(-2, -1, 0);
    private static final double HIGHEST_VALUE_FACTOR = 1.0 / 7.0;

    private static final double[] READER_SCALES = {
            NoiseConstants.FROZEN_TEMPERATURE_SCALE,
            NoiseConstants.BIOME_INFO_PATCH_SCALE,
            1.0 / NoiseConstants.BIOME_INFO_THRESHOLD_DIVISOR};

    private static PerlinSimplexNoise noise() {
        return new PerlinSimplexNoise(new WorldgenRandom(new LegacyRandomSource(SEED)), OCTAVES);
    }

    private static CuboidSimplexStandIn[] standIns(CuboidAtlas atlas, double scale) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(SEED));
        CuboidSimplexStandIn[] standIns = new CuboidSimplexStandIn[OCTAVES.size()];
        double factor = 1.0;
        for (int i = 0; i < standIns.length; i++) {
            SimplexNoise level = new SimplexNoise(random);
            standIns[i] = CuboidSimplexStandIn.of(atlas, scale * factor,
                    ((SimplexNoiseAccessor) (Object) level).exotic_worlds$permutations());
            factor /= 2.0;
        }

        return standIns;
    }

    private static double bound(PerlinSimplexNoise noise, WorldFold fold, double scale, double x, double z) {
        return GenerationFoldContext.withFold(fold, () -> {
            try (Context.ScaleScope scope = GenerationFoldContext.getContext().withScale(scale)) {
                return noise.getValue(x, z, false);
            }
        });
    }

    @Test
    void theBoundNoiseSumsAStandInPerLevel() {
        Random random = new Random(SEED);
        PerlinSimplexNoise noise = noise();
        for (CuboidAtlas atlas : atlases()) {
            WorldFold fold = cuboidFold(atlas);
            for (double scale : READER_SCALES) {
                CuboidSimplexStandIn[] standIns = standIns(atlas, scale);
                for (int i = 0; i < SAMPLES; i++) {
                    CuboidFace face = atlas.faces().get(random.nextInt(atlas.faces().size()));
                    double x = face.minBlockX() + random.nextDouble() * face.widthBlocks();
                    double z = face.minBlockZ() + random.nextDouble() * face.depthBlocks();
                    assertEquals(levelSum(standIns, x, z), bound(noise, fold, scale, x, z),
                            "at (" + x + ", " + z + ") on " + face.side() + " at scale " + scale);
                }
            }
        }
    }

    private static double levelSum(CuboidSimplexStandIn[] standIns, double x, double z) {
        double value = 0.0;
        double valueFactor = HIGHEST_VALUE_FACTOR;
        for (CuboidSimplexStandIn standIn : standIns) {
            value += standIn.sample(x, z) * valueFactor;
            valueFactor *= 2.0;
        }

        return value;
    }

    @Test
    void aBlockOutsideEveryFaceIsRefused() {
        CuboidAtlas atlas = atlases()[1];
        WorldFold fold = cuboidFold(atlas);
        CuboidFace top = CuboidFixtures.face(atlas, CuboidFace.Side.TOP);
        assertThrows(IllegalArgumentException.class, () -> bound(noise(), fold,
                NoiseConstants.BIOME_INFO_EDGE_SCALE, top.blockX(top.widthBlocks()), top.blockZ(0)));
    }
}
