package com.exoticworlds.engine.noise;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

class NetherColumnProbeTest {
    private static final int CHUNK_BLOCKS = 16;
    private static final int UNBOUNDED_CHUNKS = 0;
    private static final int UNBOUNDED_WINDOW_BLOCKS = 512;
    private static final int GRID = 16;
    private static final int SEEDS = 4;
    private static final long SEED_BASE = 0x5EED5EED5L;
    private static final long SEED_STEP = 0x9E3779B97F4A7C15L;
    private static final double VANILLA_WINDOW_SPAN = 1.0E6;
    private static final int TOP_LEVELS = 3;
    private static final double MAX_FOLDED_DRIFT = 0.15;

    private static HolderLookup.Provider holders;
    private static NoiseGeneratorSettings netherSettings;
    private static Holder<NoiseGeneratorSettings> settingsHolder;
    private static LevelHeightAccessor heightAccessor;
    private static BlockState defaultBlock;

    private record Gate(String size, String path, double control, double folded) {
    }

    private record Measurement(String report, Gate chain, Gate density) {
    }

    @BeforeAll
    static void bootstrapVanilla() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        StartupRegistrations.options();
        holders = VanillaRegistries.createWorldLookup();
        settingsHolder =
                holders.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.NETHER);
        netherSettings = settingsHolder.value();
        NoiseSettings noiseSettings = netherSettings.noiseSettings();
        heightAccessor = LevelHeightAccessor.create(noiseSettings.minY(), noiseSettings.height());
        defaultBlock = netherSettings.defaultBlock();
    }

    record WorldSize(String name, int xChunks, int zChunks) {
        WorldFold fold() {
            if (this.zChunks == UNBOUNDED_CHUNKS) {
                return WorldFolds.of(ShapeFixtures.cylinder(
                        WorldLoopBounds.ofWidth(Direction.Axis.X, this.xChunks)));
            }

            if (this.xChunks == UNBOUNDED_CHUNKS) {
                return WorldFolds.of(ShapeFixtures.cylinder(
                        WorldLoopBounds.ofWidth(Direction.Axis.Z, this.zChunks)));
            }

            return WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(
                    -(this.xChunks / 2), this.xChunks - this.xChunks / 2,
                    -(this.zChunks / 2), this.zChunks - this.zChunks / 2)));
        }

        int spanBlocks(int chunks) {
            return chunks == UNBOUNDED_CHUNKS ? UNBOUNDED_WINDOW_BLOCKS : chunks * CHUNK_BLOCKS;
        }

        int spanX() {
            return spanBlocks(this.xChunks);
        }

        int spanZ() {
            return spanBlocks(this.zChunks);
        }
    }

    static final List<WorldSize> SIZES = List.of(
            new WorldSize("square 16x16 chunks (256x256 blocks)", 16, 16),
            new WorldSize("square 32x32 chunks (512x512 blocks)", 32, 32),
            new WorldSize("square 64x64 chunks (1024x1024 blocks)", 64, 64),
            new WorldSize("square 128x128 chunks (2048x2048 blocks)", 128, 128),
            new WorldSize("rect 16x64 chunks (256x1024 blocks)", 16, 64),
            new WorldSize("rect 64x16 chunks (1024x256 blocks)", 64, 16),
            new WorldSize("cylinder x=16 chunks (256 blocks), z unbounded", 16, UNBOUNDED_CHUNKS),
            new WorldSize("cylinder z=32 chunks (512 blocks), x unbounded", UNBOUNDED_CHUNKS, 32));

    private static final List<WorldSize> GRADED_SIZES = List.of(SIZES.get(0), SIZES.get(4), SIZES.get(7));

    @Test
    void measuresNetherColumnsThroughTheRealChain() {
        measure(GRADED_SIZES, Path.of("build", "reports", "nether-column-probe.txt"));
    }

    void measure(List<WorldSize> sizes, Path out) {
        StringBuilder report = new StringBuilder();
        report.append("Nether column probe — vanilla NoiseBasedChunkGenerator.getBaseColumn over")
                .append(" NoiseGeneratorSettings.NETHER: full router, postProcess, cell interpolation, aquifer and fluid picker.\n")
                .append("chain = getBaseColumn, solid is the default block; density = router finalDensity > 0, no cells and no aquifer.\n")
                .append("Folded and control runs are the same code — the control compiles its RandomState without the fold and binds WorldFolds.NOOP, the folded run compiles it with the fold.\n\n");

        List<Measurement> measurements = sizes.parallelStream().map(this::measureSize).toList();
        for (Measurement measurement : measurements) {
            report.append(measurement.report());
        }

        try {
            Files.createDirectories(out.getParent());
            Files.writeString(out, report.toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        for (Measurement measurement : measurements) {
            assertDrift(measurement.chain());
            assertDrift(measurement.density());
        }
    }

    private static void assertDrift(Gate gate) {
        double drift = Math.abs(gate.folded() - gate.control());
        assertTrue(drift <= MAX_FOLDED_DRIFT, String.format(Locale.ROOT,
                "%s (%s): folded floor_top1 %.3f drifted %.3f off the unfolded control %.3f",
                gate.size(), gate.path(), gate.folded(), drift, gate.control()));
    }

    private Measurement measureSize(WorldSize size) {
        StringBuilder report = new StringBuilder();
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.NETHER_WASTES)),
                settingsHolder);
        ColumnSampler chain = (state, x, z) -> chainColumn(generator, state, x, z);
        WorldFold fold = size.fold();
        double stepX = size.spanX() / (double) GRID;
        double stepZ = size.spanZ() / (double) GRID;
        Random windows = new Random(SEED_BASE);
        report.append("  ").append(size.name())
                .append(String.format(Locale.ROOT, " stride %.0fx%.0f blocks%n", stepX, stepZ));
        double vanillaTop1Sum = 0.0;
        double foldedTop1Sum = 0.0;
        double densityControlTop1Sum = 0.0;
        double densityFoldedTop1Sum = 0.0;
        for (int s = 0; s < SEEDS; s++) {
            long seed = SEED_BASE + s * SEED_STEP;
            RandomState controlState = RandomState.create(holders.lookupOrThrow(Registries.NOISE), seed,
                    netherSettings);
            RandomState foldedState = GenerationFoldContext.withRouterBuild(fold, LevelStem.NETHER,
                    List.copyOf(StartupRegistrations.noiseFeaturesFor(fold.getOptions())),
                    () -> RandomState.create(holders.lookupOrThrow(Registries.NOISE), seed, netherSettings));
            int windowX = (int) (windows.nextDouble() * VANILLA_WINDOW_SPAN);
            int windowZ = (int) (windows.nextDouble() * VANILLA_WINDOW_SPAN);

            int foldedX = -size.spanX() / 2;
            int foldedZ = -size.spanZ() / 2;
            Relief control = measureRelief(controlState, WorldFolds.NOOP, windowX, windowZ,
                    stepX, stepZ, chain);
            Relief folded = measureRelief(foldedState, fold, foldedX, foldedZ,
                    stepX, stepZ, chain);
            Relief densityControl = measureRelief(controlState, WorldFolds.NOOP, windowX, windowZ,
                    stepX, stepZ, this::densityColumn);
            Relief densityFolded = measureRelief(foldedState, fold, foldedX, foldedZ,
                    stepX, stepZ, this::densityColumn);
            vanillaTop1Sum += control.floorTop1Share();
            foldedTop1Sum += folded.floorTop1Share();
            densityControlTop1Sum += densityControl.floorTop1Share();
            densityFoldedTop1Sum += densityFolded.floorTop1Share();
            report.append(String.format(Locale.ROOT, "    seed %d chain   control: %s%n", s, control.line()));
            report.append(String.format(Locale.ROOT, "    seed %d chain   folded:  %s%n", s, folded.line()));
            report.append(String.format(Locale.ROOT, "    seed %d density control: %s%n", s, densityControl.line()));
            report.append(String.format(Locale.ROOT, "    seed %d density folded:  %s%n", s, densityFolded.line()));
        }
        report.append(String.format(Locale.ROOT, "    mean floor_top1 chain:   control %.3f | folded %.3f%n",
                vanillaTop1Sum / SEEDS, foldedTop1Sum / SEEDS));
        report.append(String.format(Locale.ROOT, "    mean floor_top1 density: control %.3f | folded %.3f%n",
                densityControlTop1Sum / SEEDS, densityFoldedTop1Sum / SEEDS));
        return new Measurement(report.toString(),
                new Gate(size.name(), "chain", vanillaTop1Sum / SEEDS, foldedTop1Sum / SEEDS),
                new Gate(size.name(), "density", densityControlTop1Sum / SEEDS, densityFoldedTop1Sum / SEEDS));
    }

    private record Relief(double floorTop1Share, double floorTop3Share, int distinctFloorLevels,
            double meanNeighborDelta, double ceilingTop1Share, int distinctCeilingLevels, double solidShare) {
        String line() {
            return String.format(Locale.ROOT,
                    "floor_top1=%.3f floor_top3=%.3f floor_levels=%d neighbor_delta=%.2f blocks"
                            + " ceiling_top1=%.3f ceiling_levels=%d solid_share=%.3f",
                    this.floorTop1Share, this.floorTop3Share, this.distinctFloorLevels, this.meanNeighborDelta,
                    this.ceilingTop1Share, this.distinctCeilingLevels, this.solidShare);
        }
    }

    private interface ColumnSampler {
        boolean[] sample(RandomState randomState, int blockX, int blockZ);
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Columns(int[][] floors, int[][] ceilings, long solidBlocks) {
    }

    private Relief measureRelief(RandomState randomState, WorldFold fold, int originX, int originZ,
            double stepX, double stepZ, ColumnSampler sampler) {
        Columns columns = sampleColumns(randomState, fold, originX, originZ, stepX, stepZ, sampler);
        return relief(columns, meanNeighborDelta(columns.floors()));
    }

    private Columns sampleColumns(RandomState randomState, WorldFold fold, int originX, int originZ,
            double stepX, double stepZ, ColumnSampler sampler) {
        int minY = heightAccessor.getMinY();
        int heightBlocks = heightAccessor.getHeight();
        int[][] floors = new int[GRID][GRID];
        int[][] ceilings = new int[GRID][GRID];
        long solidBlocks = 0;

        for (int i = 0; i < GRID; i++) {
            int blockX = originX + (int) Math.round(i * stepX);
            for (int j = 0; j < GRID; j++) {
                int blockZ = originZ + (int) Math.round(j * stepZ);
                boolean[] solid = GenerationFoldContext.withFold(fold,
                        () -> sampler.sample(randomState, blockX, blockZ));

                int floor = minY - 1;
                for (int y = 0; y < heightBlocks && solid[y]; y++) {
                    floor = minY + y;
                }

                int ceiling = minY + heightBlocks;
                for (int y = heightBlocks - 1; y >= 0 && solid[y]; y--) {
                    ceiling = minY + y;
                }

                for (boolean block : solid) {
                    if (block) {
                        solidBlocks++;
                    }
                }

                floors[i][j] = floor;
                ceilings[i][j] = ceiling;
            }
        }

        return new Columns(floors, ceilings, solidBlocks);
    }

    private static double meanNeighborDelta(int[][] floors) {
        double neighborSum = 0.0;
        int neighborCount = 0;
        for (int i = 0; i < GRID; i++) {
            for (int j = 0; j < GRID; j++) {
                if (i + 1 < GRID) {
                    neighborSum += Math.abs(floors[i + 1][j] - floors[i][j]);
                    neighborCount++;
                }

                if (j + 1 < GRID) {
                    neighborSum += Math.abs(floors[i][j + 1] - floors[i][j]);
                    neighborCount++;
                }
            }
        }

        return neighborSum / neighborCount;
    }

    private Relief relief(Columns columns, double meanNeighborDelta) {
        int minY = heightAccessor.getMinY();
        int heightBlocks = heightAccessor.getHeight();
        Histogram floorHistogram = Histogram.of(columns.floors(), minY, heightBlocks);
        Histogram ceilingHistogram = Histogram.of(columns.ceilings(), minY, heightBlocks);
        return new Relief(floorHistogram.topShare(1), floorHistogram.topShare(TOP_LEVELS),
                floorHistogram.distinct(), meanNeighborDelta,
                ceilingHistogram.topShare(1), ceilingHistogram.distinct(),
                columns.solidBlocks() / (double) (GRID * GRID * heightBlocks));
    }

    private static boolean[] chainColumn(NoiseBasedChunkGenerator generator, RandomState randomState,
            int blockX, int blockZ) {
        NoiseColumn column = generator.getBaseColumn(blockX, blockZ, heightAccessor, randomState);
        int minY = heightAccessor.getMinY();
        boolean[] solid = new boolean[heightAccessor.getHeight()];
        for (int i = 0; i < solid.length; i++) {
            solid[i] = column.getBlock(minY + i) == defaultBlock;
        }

        return solid;
    }

    private boolean[] densityColumn(RandomState randomState, int blockX, int blockZ) {
        DensitySampler density = randomState.getSampler(randomState.router.finalDensity());
        int minY = heightAccessor.getMinY();
        boolean[] solid = new boolean[heightAccessor.getHeight()];
        for (int i = 0; i < solid.length; i++) {
            solid[i] = density.sampleValue(SamplerContext.EMPTY_UNCACHED, blockX, minY + i, blockZ) > 0.0F;
        }

        return solid;
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Histogram(int[] counts, int total) {
        static Histogram of(int[][] levels, int minY, int heightBlocks) {
            int[] counts = new int[heightBlocks + 2];
            int total = 0;
            for (int[] row : levels) {
                for (int level : row) {
                    counts[level - (minY - 1)]++;
                    total++;
                }
            }
            return new Histogram(counts, total);
        }

        double topShare(int take) {
            int[] sorted = this.counts.clone();
            Arrays.sort(sorted);
            int sum = 0;
            for (int i = 0; i < take; i++) {
                sum += sorted[sorted.length - 1 - i];
            }
            return sum / (double) this.total;
        }

        int distinct() {
            int distinct = 0;
            for (int count : this.counts) {
                if (count > 0) {
                    distinct++;
                }
            }
            return distinct;
        }
    }
}
