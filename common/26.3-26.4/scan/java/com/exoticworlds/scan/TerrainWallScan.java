package com.exoticworlds.scan;

import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.PeriodicFolds;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.engine.noise.ClimateScanFixture;
import com.exoticworlds.engine.noise.ClimateScanFixture.WorldType;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.flat.noise.LapFloor;
import com.exoticworlds.shape.flat.noise.OctaveVarianceCorrection;
import com.exoticworlds.shape.feature.compactbiomes.ClimateCompression;
import static com.exoticworlds.engine.noise.ClimateScanFixture.TYPES;
import static com.exoticworlds.engine.noise.ClimateScanFixture.noiseParameters;
import static com.exoticworlds.engine.noise.ClimateScanFixture.randomState;
import static com.exoticworlds.engine.noise.ClimateScanFixture.settingsOf;
import static com.exoticworlds.engine.noise.ClimateScanFixture.torusOfWidth;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;


import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class TerrainWallScan {
    private static final long WALL_SEED = -4241666765127210365L;

    private static final int WALL_SEEDS = 10;

    private static final int WIDTH_BLOCKS = 512;

    static final int CELL_WIDTH_BLOCKS = 4;

    private static final int CELL_HEIGHT_BLOCKS = 8;

    private static final int LEVELS_BELOW_SEA = 1;

    private static final int LEVELS_ABOVE_SEA = 4;

    private static final double BLADE_BLOCKS = 1.5;

    private static final int RIDGE_CORNERS = 3;

    private static final double WIDE = CELL_WIDTH_BLOCKS * 2.0;

    private static final int WORST_SITES = 12;

    private static final String SCAN = "terrain-wall";

    private static final long SEED_STEP = 0x9E3779B97F4A7C15L;

    private static final Path REPORT = ScanReports.DIRECTORY.resolve("terrain-wall-scan.txt");

    private static final Path OCTAVE_REPORT = ScanReports.DIRECTORY.resolve("terrain-wall-octaves.txt");

    private static final double CLIMATE_XZ_SCALE = 0.25;

    private static final double HORIZONTAL_SHARE = 0.0;

    private static final List<ResourceKey<NormalNoise>> TERRAIN_FIELDS = List.of(
            Noises.CONTINENTALNESS, Noises.EROSION, Noises.RIDGE, Noises.TEMPERATURE, Noises.VEGETATION);

    private static final Set<ResourceKey<NormalNoise>> CLIMATE_FIELDS = Set.of(Noises.TEMPERATURE, Noises.VEGETATION);

    private record Site(int blockX, int blockY, int blockZ, double thicknessBlocks, double density,
            double continents, double erosion, double ridges, double depth) {
    }

    private record Field(String name, double mean, double spread, double min, double max, double gradientMean,
            double gradientMax) {
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Pass(String name, List<Site> blades, int[] bladesPerLevel, List<Field> fields, double landShare) {
    }

    private record SeedPasses(Pass torus, Pass control) {
    }

    @BeforeAll
    static void bootstrapVanilla() {
        ClimateScanFixture.bootstrapVanilla();
    }

    @Test
    void locatesTheThinTerrainWallsOfACompactedLap() {
        WorldType type = TYPES.getFirst();
        List<SeedPasses> seeds = ScanSeeds.inOrder(WALL_SEEDS, s -> {
            long seed = WALL_SEED + s * SEED_STEP;
            Pass torus = pass("torus " + WIDTH_BLOCKS + " blocks", type, torusOfWidth(WIDTH_BLOCKS), seed);
            Pass control = pass("control (unbounded vanilla)", type, PeriodicFolds.NOOP, seed);
            ScanReports.note(SCAN, "wall", "type=" + type.name() + " width=" + WIDTH_BLOCKS + " seed=" + seed
                    + " blades=" + torus.blades().size());
            return new SeedPasses(torus, control);
        });
        List<Pass> torusPasses = seeds.stream().map(SeedPasses::torus).toList();
        List<Pass> controlPasses = seeds.stream().map(SeedPasses::control).toList();

        Pass folded = torusPasses.getFirst();
        Pass control = controlPasses.getFirst();

        StringBuilder report = new StringBuilder();
        report.append("Terrain wall scan - final density on the generator's own cell lattice, over ")
                .append(WALL_SEEDS).append(" seeds from ").append(WALL_SEED).append(", world type ")
                .append(type.name()).append(".")
                .append(System.lineSeparator())
                .append("The generator interpolates final density over ").append(CELL_WIDTH_BLOCKS).append("x")
                .append(CELL_HEIGHT_BLOCKS).append("x").append(CELL_WIDTH_BLOCKS)
                .append("-block cells, so a corner grid of that step carries the whole shape of the terrain.")
                .append(System.lineSeparator())
                .append("thickness = width in blocks of the solid band around a corner, from the linear crossing")
                .append(" to its two neighbors along one axis; a blade is under ")
                .append(String.format(Locale.ROOT, "%.1f", BLADE_BLOCKS))
                .append(" blocks across one axis while at least ").append(RIDGE_CORNERS)
                .append(" corners stay solid along the other.").append(System.lineSeparator())
                .append("Levels: ").append(LEVELS_BELOW_SEA).append(" below and ").append(LEVELS_ABOVE_SEA)
                .append(" above sea level, one per cell height.").append(System.lineSeparator())
                .append("Every field row is read at sea level over the whole lap; grad = absolute change between")
                .append(" corners ").append(CELL_WIDTH_BLOCKS).append(" blocks apart.").append(System.lineSeparator())
                .append("per level = blades found at each level, lowest first.").append(System.lineSeparator())
                .append("The control binds PeriodicFolds.NOOP, so it reads the same window of an unbounded vanilla")
                .append(" world - the same seed, the same coordinates, no fold.").append(System.lineSeparator())
                .append("Jaggedness is not a member of NoiseRouter and is not reported.")
                .append(System.lineSeparator())
                .append("Criterion: the per-site-count clause. The table below is the sampled reading;")
                .append(" the detailed block under it is the first seed alone, kept for comparison with")
                .append(" earlier reports. No blade site is a closing condition; the only assertion is a")
                .append(" blindness guard on an all-water or all-land control window, run on every seed.")
                .append(System.lineSeparator()).append(System.lineSeparator());

        report.append(String.format(Locale.ROOT, "  %-22s %13s %11s %15s %13s%n",
                "seed", "torus blades", "torus land", "control blades", "control land"));

        for (int s = 0; s < WALL_SEEDS; s++) {
            report.append(String.format(Locale.ROOT, "  %-22d %13d %11.3f %15d %13.3f%n",
                    WALL_SEED + s * SEED_STEP, torusPasses.get(s).blades().size(),
                    torusPasses.get(s).landShare(), controlPasses.get(s).blades().size(),
                    controlPasses.get(s).landShare()));
        }

        report.append(System.lineSeparator());
        for (Pass pass : List.of(folded, control)) {
            appendPass(report, pass);
        }

        List<String> blind = new ArrayList<>();

        for (int s = 0; s < WALL_SEEDS; s++) {
            double share = controlPasses.get(s).landShare();
            if (share <= 0.0 || share >= 1.0) {
                blind.add(Long.toString(WALL_SEED + s * SEED_STEP));
            }
        }

        report.append("Blind control windows - all water or all land, so that seed measures nothing: ")
                .append(blind.isEmpty() ? "none" : String.join(", ", blind))
                .append(System.lineSeparator())
                .append("A seed's land share is its own luck, from 0.00 to 0.85, so one blind window is a")
                .append(" reading and not a fault; the guard closes only when every seed is blind.")
                .append(System.lineSeparator());

        ScanReports.write(REPORT, ScanReports.population(WALL_SEEDS, WALL_SEED, SEED_STEP,
                "the whole lattice of a lap per seed, so ten at one width is what the set affords"),
                report.toString());

        assertTrue(blind.size() < WALL_SEEDS,
                "every control window is all water or all land, so the scan measures nothing");
    }

    @Test
    void readsWhatTheFoldAppliesToEachOctaveOfEveryClimateField() {
        PeriodicFold fold = torusOfWidth(WIDTH_BLOCKS);
        WrapDomain xDomain = fold.getBlockLattice().getX();
        WrapDomain zDomain = fold.getBlockLattice().getZ();

        StringBuilder report = new StringBuilder();
        report.append("Octave table - what the fold applies to every octave of the router's climate fields on a ")
                .append(WIDTH_BLOCKS).append("-block torus, read off the code that applies it.")
                .append(System.lineSeparator())
                .append("Every field reaches the sampler as a shifted_noise at xz scale ").append(CLIMATE_XZ_SCALE)
                .append(" with no vertical share, so the octave scale is ").append(CLIMATE_XZ_SCALE)
                .append(" x compression x 2^firstOctave x 2^octave.").append(System.lineSeparator())
                .append("compression = ClimateCompression.factor under Compact biomes Auto.")
                .append(System.lineSeparator())
                .append("cells = cells the octave carries over one lap; period = the lattice it closes on, marked")
                .append(" floored where the natural one falls under 2 and LapFloor hands out its own.")
                .append(System.lineSeparator())
                .append("damp = OctaveVarianceCorrection.factor, gain = its anchor gain; an octave the floor")
                .append(" never caught takes damp 1 and gain 0.")
                .append(System.lineSeparator())
                .append("Criterion: none. This table reads what the fold applies to each octave and measures")
                .append(" no terrain, so it gates nothing.")
                .append(System.lineSeparator()).append(System.lineSeparator());

        for (ResourceKey<NormalNoise> key : TERRAIN_FIELDS) {
            appendField(report, key, xDomain, zDomain, fold);
        }

        ScanReports.write(OCTAVE_REPORT, ScanReports.noPopulation(
                "the router's own amplitude weights, read without a world"), report.toString());
    }

    private static void appendField(StringBuilder report, ResourceKey<NormalNoise> key,
            WrapDomain xDomain, WrapDomain zDomain, WorldFold fold) {
        NormalNoise.Parameters parameters = noiseParameters(key).parameters;
        DoubleList amplitudes = ClimateCompression.octaveAmplitudes(parameters);
        double lowestFreqInputFactor = Math.pow(2.0, parameters.baseOctave());
        double compression = ClimateCompression.factor(fold, CLIMATE_FIELDS.contains(key), amplitudes,
                lowestFreqInputFactor, CLIMATE_XZ_SCALE, HORIZONTAL_SHARE);

        report.append("  ").append(key.identifier().getPath())
                .append(String.format(Locale.ROOT, ", first octave %d, compression %.3f%n",
                        parameters.baseOctave(), compression));
        report.append(String.format(Locale.ROOT, "    %-7s %10s %9s %8s %7s %7s%n",
                "octave", "amplitude", "cells", "period", "damp", "gain"));

        for (int i = 0; i < amplitudes.size(); i++) {
            double scale = CLIMATE_XZ_SCALE * compression * lowestFreqInputFactor * Math.pow(2.0, i);
            long natural = Math.round(WIDTH_BLOCKS * scale);
            report.append(String.format(Locale.ROOT, "    %-7d %10.3f %9.4f %8s %7.3f %7.3f%n",
                    i, amplitudes.getDouble(i), WIDTH_BLOCKS * scale,
                    natural < 2L ? natural + " floored" : Long.toString(natural),
                    OctaveVarianceCorrection.factor(xDomain, zDomain, scale, HORIZONTAL_SHARE),
                    OctaveVarianceCorrection.anchorGain(xDomain, zDomain, scale, HORIZONTAL_SHARE)));
        }

        report.append(System.lineSeparator());
    }

    private static void appendPass(StringBuilder report, Pass pass) {
        report.append("  ").append(pass.name()).append(System.lineSeparator());
        report.append(String.format(Locale.ROOT, "    land share %.3f, blades %d, per level %s%n",
                pass.landShare(), pass.blades().size(), levels(pass.bladesPerLevel())));
        report.append(String.format(Locale.ROOT, "    %-16s %9s %9s %9s %9s %10s %10s%n",
                "field", "mean", "spread", "min", "max", "grad mean", "grad max"));

        for (Field field : pass.fields()) {
            report.append(String.format(Locale.ROOT, "    %-16s %9.4f %9.4f %9.4f %9.4f %10.4f %10.4f%n",
                    field.name(), field.mean(), field.spread(), field.min(), field.max(),
                    field.gradientMean(), field.gradientMax()));
        }

        if (!pass.blades().isEmpty()) {
            report.append(String.format(Locale.ROOT, "    %-22s %9s %9s %10s %9s %9s %9s%n",
                    "thinnest blades", "thick", "density", "continents", "erosion", "ridges", "depth"));

            for (Site site : pass.blades().stream()
                    .sorted(Comparator.comparingDouble(Site::thicknessBlocks))
                    .limit(WORST_SITES)
                    .toList()) {
                report.append(String.format(Locale.ROOT, "    %-22s %9.2f %9.4f %10.4f %9.4f %9.4f %9.4f%n",
                        site.blockX() + " " + site.blockY() + " " + site.blockZ(),
                        site.thicknessBlocks(), site.density(), site.continents(), site.erosion(), site.ridges(),
                        site.depth()));
            }
        }

        report.append(System.lineSeparator());
    }

    private static Pass pass(String name, WorldType type, WorldFold fold, long seed) {
        RandomState randomState = randomState(type, fold, seed);
        NoiseRouter router = randomState.router;
        int seaLevel = settingsOf(type).seaLevel();
        int corners = WIDTH_BLOCKS / CELL_WIDTH_BLOCKS;
        List<Site> blades = new ArrayList<>();
        List<Field> fields = new ArrayList<>();
        double[] land = new double[1];
        int[] perLevel = new int[LEVELS_BELOW_SEA + LEVELS_ABOVE_SEA + 1];

        GenerationFoldContext.runWithFold(fold, () -> {
            double[] sea = grid(randomState, router.finalDensity(), corners, seaLevel);
            fields.add(field("final density", sea, corners));
            fields.add(field("continents", grid(randomState, router.continents(), corners, seaLevel), corners));
            fields.add(field("erosion", grid(randomState, router.erosion(), corners, seaLevel), corners));
            fields.add(field("ridges", grid(randomState, router.ridges(), corners, seaLevel), corners));
            fields.add(field("depth", grid(randomState, router.depth(), corners, seaLevel), corners));
            land[0] = solidShare(sea);

            for (int level = -LEVELS_BELOW_SEA; level <= LEVELS_ABOVE_SEA; level++) {
                int blockY = seaLevel + level * CELL_HEIGHT_BLOCKS;
                double[] density = level == 0 ? sea : grid(randomState, router.finalDensity(), corners, blockY);
                int before = blades.size();
                collectBlades(blades, randomState, density, corners, blockY);
                perLevel[level + LEVELS_BELOW_SEA] = blades.size() - before;
            }
        });

        return new Pass(name, List.copyOf(blades), perLevel, List.copyOf(fields), land[0]);
    }

    private static String levels(int[] perLevel) {
        StringBuilder counts = new StringBuilder();

        for (int index = 0; index < perLevel.length; index++) {
            counts.append(index == 0 ? "" : "/").append(perLevel[index]);
        }

        return counts.toString();
    }

    private static void collectBlades(List<Site> blades, RandomState state, double[] density, int corners,
            int blockY) {
        for (int ix = 0; ix < corners; ix++) {
            for (int iz = 0; iz < corners; iz++) {
                if (at(density, corners, ix, iz) <= 0.0) {
                    continue;
                }

                double acrossX = thicknessBlocks(density, corners, ix, iz, true);
                double acrossZ = thicknessBlocks(density, corners, ix, iz, false);
                boolean wall = (acrossX < BLADE_BLOCKS && solidRun(density, corners, ix, iz, false) >= RIDGE_CORNERS)
                        || (acrossZ < BLADE_BLOCKS && solidRun(density, corners, ix, iz, true) >= RIDGE_CORNERS);
                if (!wall) {
                    continue;
                }

                int blockX = ix * CELL_WIDTH_BLOCKS;
                int blockZ = iz * CELL_WIDTH_BLOCKS;
                NoiseRouter router = state.router;
                blades.add(new Site(blockX, blockY, blockZ, Math.min(acrossX, acrossZ),
                        at(density, corners, ix, iz),
                        valueAt(state, router.continents(), blockX, blockY, blockZ),
                        valueAt(state, router.erosion(), blockX, blockY, blockZ),
                        valueAt(state, router.ridges(), blockX, blockY, blockZ),
                        valueAt(state, router.depth(), blockX, blockY, blockZ)));
            }
        }
    }

    private static double thicknessBlocks(double[] density, int corners, int ix, int iz, boolean alongX) {
        double here = at(density, corners, ix, iz);
        double before = alongX ? at(density, corners, ix - 1, iz) : at(density, corners, ix, iz - 1);
        double after = alongX ? at(density, corners, ix + 1, iz) : at(density, corners, ix, iz + 1);
        if (before > 0.0 || after > 0.0) {
            return WIDE;
        }

        return CELL_WIDTH_BLOCKS * (here / (here - before)) + CELL_WIDTH_BLOCKS * (here / (here - after));
    }

    private static int solidRun(double[] density, int corners, int ix, int iz, boolean alongX) {
        int run = 1;

        for (int step = 1; step < corners; step++) {
            double forward = alongX ? at(density, corners, ix + step, iz) : at(density, corners, ix, iz + step);
            if (forward <= 0.0) {
                break;
            }

            run++;
        }

        for (int step = 1; step < corners; step++) {
            double back = alongX ? at(density, corners, ix - step, iz) : at(density, corners, ix, iz - step);
            if (back <= 0.0) {
                break;
            }

            run++;
        }

        return run;
    }

    private static double[] grid(RandomState state, DensityFunction function, int corners, int blockY) {
        DensitySampler sampler = state.getSampler(function);
        double[] values = new double[corners * corners];

        for (int ix = 0; ix < corners; ix++) {
            for (int iz = 0; iz < corners; iz++) {
                values[ix * corners + iz] = sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, ix * CELL_WIDTH_BLOCKS, blockY,
                        iz * CELL_WIDTH_BLOCKS);
            }
        }

        return values;
    }

    static double valueAt(RandomState state, DensityFunction function, int blockX, int blockY,
            int blockZ) {
        return state.getSampler(function).sampleValue(SamplerContext.EMPTY_UNCACHED, blockX, blockY, blockZ);
    }

    private static Field field(String name, double[] values, int corners) {
        double sum = 0.0;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double gradientSum = 0.0;
        double gradientMax = 0.0;

        for (int ix = 0; ix < corners; ix++) {
            for (int iz = 0; iz < corners; iz++) {
                double here = at(values, corners, ix, iz);
                sum += here;
                min = Math.min(min, here);
                max = Math.max(max, here);

                double alongX = Math.abs(at(values, corners, ix + 1, iz) - here);
                double alongZ = Math.abs(at(values, corners, ix, iz + 1) - here);
                gradientSum += alongX + alongZ;
                gradientMax = Math.max(gradientMax, Math.max(alongX, alongZ));
            }
        }

        double mean = sum / values.length;
        double variance = 0.0;

        for (double value : values) {
            variance += (value - mean) * (value - mean);
        }

        return new Field(name, mean, Math.sqrt(variance / values.length), min, max,
                gradientSum / (values.length * 2), gradientMax);
    }

    private static double solidShare(double[] values) {
        int solid = 0;

        for (double value : values) {
            if (value > 0.0) {
                solid++;
            }
        }

        return solid / (double) values.length;
    }

    private static double at(double[] values, int corners, int ix, int iz) {
        return values[Math.floorMod(ix, corners) * corners + Math.floorMod(iz, corners)];
    }
}
