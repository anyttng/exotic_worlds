package com.exoticworlds.engine.noise;

import static com.exoticworlds.engine.noise.ClimateScanFixture.cylinderOfWidth;
import static com.exoticworlds.engine.noise.ClimateScanFixture.noiseParameters;
import static com.exoticworlds.engine.noise.ClimateScanFixture.torusOfWidth;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.noise.AxisDivisors;
import com.exoticworlds.shape.flat.noise.PeriodicOctaveSampler;
import com.exoticworlds.shape.flat.noise.PeriodicOctaves;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.generator.NoiseFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class NoiseVolumeEqualityTest {
    private static final int WIDTH_BLOCKS = 512;
    private static final int SKEW_CHUNKS = 5;
    private static final double CELL_DIVISOR_BLOCKS = 16.0;
    private static final long SEED = 0x7E57AB1EL;
    private static final int VOLUMES = 3;
    private static final int LOWEST_Y = -64;
    private static final int HEIGHT_BLOCKS = 384;

    private static final int CELL_WIDTH_BLOCKS = 4;
    private static final int CELL_HEIGHT_BLOCKS = 8;
    private static final int CELL_VOLUME_XZ = 5;
    private static final int CELL_VOLUME_Y = 6;
    private static final int BLOCK_VOLUME_XZ = 4;
    private static final int BLOCK_VOLUME_Y = 24;

    private static final BlendedNoise OVERWORLD_BLENDED = new BlendedNoise(0.25, 0.125, 80.0, 160.0, 8.0);

    private static final List<ResourceKey<NormalNoise>> NOISES = List.of(Noises.CONTINENTALNESS, Noises.EROSION,
            Noises.TEMPERATURE, Noises.RIDGE, Noises.JAGGED, Noises.CAVE_CHEESE, Noises.SPAGHETTI_3D_1,
            Noises.NOODLE, Noises.AQUIFER_BARRIER, Noises.SURFACE);

    private record Scales(double xz, double y) {
    }

    private static final List<Scales> SCALES = List.of(new Scales(0.25, 0.0), new Scales(1.0, 1.0),
            new Scales(0.5, 0.25));

    private record World(String name, PeriodicFold fold) {
    }

    private record Frame(String name, NoiseFrame frame) {
    }

    private static final List<Frame> FRAMES = List.of(
            new Frame("undivided", NoiseFrame.UNDECLARED),
            new Frame("cell grid", new NoiseFrame(SlotAxes.DEFAULT,
                    new AxisDivisors(CELL_DIVISOR_BLOCKS, CELL_DIVISOR_BLOCKS),
                    GenerationFoldContext.UNDECLARED_VERTICAL_SHARE)));

    private record Octaves(String name, NoiseStack stack, double xzScale, double yScale) {
    }

    @BeforeAll
    static void bootstrapVanilla() {
        ClimateScanFixture.bootstrapVanilla();
    }

    @Test
    void everyOctaveVolumeEqualsItsPoints() {
        List<String> broken = new ArrayList<>();
        for (World world : worlds()) {
            for (Frame frame : FRAMES) {
                for (Octaves octaves : octaves()) {
                    PeriodicOctaves compiled = PeriodicOctaveSampler.compile(world.fold(), frame.frame(),
                            octaves.xzScale(), null, octaves.stack());
                    collect(broken, world.name() + " " + frame.name() + " " + octaves.name(),
                            octaveMismatches(compiled, octaves.yScale(), new Random(SEED)));
                }
            }
        }

        assertTrue(broken.isEmpty(), "octave volumes that differ from their points: " + broken);
    }

    @Test
    void everyCompiledNoiseVolumeEqualsItsPoints() {
        List<String> broken = new ArrayList<>();
        for (World world : worlds()) {
            for (ResourceKey<NormalNoise> key : NOISES) {
                for (Scales scales : SCALES) {
                    DensitySampler sampler = DensityFunctionFixture.compile(new NoiseFunction(
                            Holder.direct(noiseParameters(key)), scales.xz(), scales.y(), DensityFunctions.zero(),
                            DensityFunctions.zero(), DensityFunctions.zero()), world.fold());
                    collect(broken, world.name() + " " + key.identifier().getPath() + " xz " + scales.xz() + " y "
                            + scales.y(), samplerMismatches(sampler, new Random(SEED)));
                }
            }
        }

        assertTrue(broken.isEmpty(), "compiled noise volumes that differ from their points: " + broken);
    }

    private static void collect(List<String> broken, String subject, int mismatches) {
        if (mismatches > 0) {
            broken.add(subject + ": " + mismatches);
        }
    }

    private static List<World> worlds() {
        return List.of(new World("torus", torusOfWidth(WIDTH_BLOCKS)),
                new World("cylinder", cylinderOfWidth(WIDTH_BLOCKS)),
                new World("lattice torus", PeriodicFolds.of(FlatShape.latticeTorus(
                        WorldLoopBounds.ofWidth(WIDTH_BLOCKS / 16), SKEW_CHUNKS))));
    }

    private static List<Octaves> octaves() {
        List<Octaves> octaves = new ArrayList<>();
        for (ResourceKey<NormalNoise> key : NOISES) {
            NoiseStack stack = (NoiseStack) noiseParameters(key).create(new LegacyRandomSource(SEED));
            for (Scales scales : SCALES) {
                octaves.add(new Octaves(key.identifier().getPath() + " xz " + scales.xz() + " y " + scales.y(),
                        stack, scales.xz(), scales.y()));
            }
        }

        BlendedNoise.FbmSet fbms = OVERWORLD_BLENDED.createFbmSet(new LegacyRandomSource(SEED));
        double limitXz = OVERWORLD_BLENDED.xzMultiplier();
        double limitY = OVERWORLD_BLENDED.yMultiplier();
        octaves.add(new Octaves("blended min limit", fbms.minLimitNoise(), limitXz, limitY));
        octaves.add(new Octaves("blended max limit", fbms.maxLimitNoise(), limitXz, limitY));
        octaves.add(new Octaves("blended main", fbms.mainNoise(), limitXz / OVERWORLD_BLENDED.xzFactor(),
                limitY / OVERWORLD_BLENDED.yFactor()));
        return octaves;
    }

    private static int octaveMismatches(PeriodicOctaves octaves, double yScale, Random random) {
        int mismatches = 0;
        for (DensityVolume volume : volumes(random)) {
            DensityBuffer buffer = DensityBuffer.createUnpooled(volume.size());
            buffer.fill(0.0F);
            octaves.addToVolume(buffer, volume, yScale);
            for (int z = 0; z < volume.sizeZ(); z++) {
                for (int x = 0; x < volume.sizeX(); x++) {
                    for (int y = 0; y < volume.sizeY(); y++) {
                        float point = octaves.sample(volume.blockX(x), volume.blockY(y) * yScale, volume.blockZ(z));
                        mismatches += isSameBits(point, buffer.get(volume.indexUnchecked(x, y, z))) ? 0 : 1;
                    }
                }
            }
        }

        return mismatches;
    }

    private static int samplerMismatches(DensitySampler sampler, Random random) {
        int mismatches = 0;
        for (DensityVolume volume : volumes(random)) {
            DensityBuffer buffer = DensityBuffer.createUnpooled(volume.size());
            sampler.sampleVolume(SamplerContext.EMPTY_UNCACHED, buffer, volume);
            for (int z = 0; z < volume.sizeZ(); z++) {
                for (int x = 0; x < volume.sizeX(); x++) {
                    for (int y = 0; y < volume.sizeY(); y++) {
                        float point = sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, volume.blockX(x),
                                volume.blockY(y), volume.blockZ(z));
                        mismatches += isSameBits(point, buffer.get(volume.indexUnchecked(x, y, z))) ? 0 : 1;
                    }
                }
            }
        }

        return mismatches;
    }

    private static List<DensityVolume> volumes(Random random) {
        List<DensityVolume> volumes = new ArrayList<>();
        for (int i = 0; i < VOLUMES; i++) {
            volumes.add(new DensityVolume(CELL_VOLUME_XZ, CELL_VOLUME_Y, CELL_VOLUME_XZ, blockIn(random),
                    LOWEST_Y + random.nextInt(HEIGHT_BLOCKS - CELL_VOLUME_Y * CELL_HEIGHT_BLOCKS), blockIn(random),
                    CELL_WIDTH_BLOCKS, CELL_HEIGHT_BLOCKS, CELL_WIDTH_BLOCKS));
            volumes.add(new DensityVolume(BLOCK_VOLUME_XZ, BLOCK_VOLUME_Y, BLOCK_VOLUME_XZ, blockIn(random),
                    LOWEST_Y + random.nextInt(HEIGHT_BLOCKS - BLOCK_VOLUME_Y), blockIn(random)));
        }

        return volumes;
    }

    private static int blockIn(Random random) {
        return random.nextInt(2 * WIDTH_BLOCKS) - WIDTH_BLOCKS;
    }

    private static boolean isSameBits(float point, float volume) {
        return Float.floatToIntBits(point) == Float.floatToIntBits(volume);
    }
}
