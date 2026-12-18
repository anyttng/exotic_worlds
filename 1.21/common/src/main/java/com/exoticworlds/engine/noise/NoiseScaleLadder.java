package com.exoticworlds.engine.noise;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.NoiseScaleRungs;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.cuboid.CuboidScaleCells;
import com.exoticworlds.engine.noise.periodic.LapFloor;

import it.unimi.dsi.fastutil.doubles.Double2DoubleMap;
import it.unimi.dsi.fastutil.doubles.Double2DoubleMaps;
import it.unimi.dsi.fastutil.doubles.Double2DoubleOpenHashMap;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class NoiseScaleLadder {
    public static final NoiseScaleLadder NONE = new NoiseScaleLadder(Map.of());

    private static final long FLOOR_CELLS = LapFloor.TWO_CELLS.period;

    private final Map<NormalNoise, Double2DoubleMap> separated;

    private NoiseScaleLadder(Map<NormalNoise, Double2DoubleMap> separated) {
        this.separated = separated;
    }

    private interface Span {
        int rungBlocks();

        long rungCells(double layerScale);

        Object latticeCells(double layerScale);
    }

    private record LapSpan(int rungBlocks) implements Span {
        @Override
        public long rungCells(double layerScale) {
            return Math.max(FLOOR_CELLS, Math.round(this.rungBlocks * layerScale));
        }

        @Override
        public Object latticeCells(double layerScale) {
            return rungCells(layerScale);
        }
    }

    private record CuboidSpan(CuboidAtlas atlas, int rungBlocks) implements Span {
        @Override
        public long rungCells(double layerScale) {
            return CuboidScaleCells.alongEdge(this.rungBlocks, layerScale);
        }

        @Override
        public Object latticeCells(double layerScale) {
            return CuboidScaleCells.perBoxAxis(this.atlas, layerScale);
        }
    }

    public static NoiseScaleLadder of(WorldFold fold, List<DensityFunction> roots) {
        Span span = spanOf(fold);
        return span == null ? NONE : of(span, roots);
    }

    private static @Nullable Span spanOf(WorldFold fold) {
        CuboidAtlas atlas = fold.getCuboidAtlas();
        if (atlas != null) {
            return new CuboidSpan(atlas, CuboidScaleCells.shortestEdgeBlocks(atlas));
        }

        int lap = ClimateScaleCompression.lapBlocks(fold);
        return lap == ClimateScaleCompression.UNBOUNDED_LAP ? null : new LapSpan(lap);
    }

    private static NoiseScaleLadder of(Span span, List<DensityFunction> roots) {
        IdentityHashMap<NormalNoise, Double2DoubleMap> separated = new IdentityHashMap<>();
        for (Scales scales : scalesOf(roots).values()) {
            if (scales.ascending().size() < 2) {
                continue;
            }

            double[] frequencies = frequencies(scales.parameters());
            if (isColliding(span, scales.ascending(), frequencies)) {
                separated.put(scales.noise(), rungs(span, scales.ascending(), lowestFrequency(frequencies)));
            }
        }

        return separated.isEmpty() ? NONE : new NoiseScaleLadder(separated);
    }

    public static double installedScale(DensityFunction.NoiseHolder holder, double xzScale) {
        return holder.noise() instanceof NoiseScaleRungs rungs ? rungOf(rungs.exotic_worlds$getScaleRungs(), xzScale) : xzScale;
    }

    public void install() {
        this.separated.forEach((noise, rungs) -> ((NoiseScaleRungs) noise).exotic_worlds$setScaleRungs(rungs));
    }

    private static double rungOf(Double2DoubleMap rungs, double xzScale) {
        return rungs.getOrDefault(xzScale, xzScale);
    }

    @SuppressWarnings("deprecation")
    private static Map<NormalNoise, Scales> scalesOf(List<DensityFunction> roots) {
        IdentityHashMap<NormalNoise, Scales> scales = new IdentityHashMap<>();
        DensityFunction.Visitor collector = new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction input) {
                switch (input) {
                    case DensityFunctions.Noise noise -> add(scales, noise.noise(), noise.xzScale());
                    case DensityFunctions.ShiftedNoise shifted -> add(scales, shifted.noise(), shifted.xzScale());
                    default -> {
                    }
                }

                return input;
            }
        };
        for (DensityFunction root : roots) {
            root.mapAll(collector);
        }

        return scales;
    }

    private static void add(Map<NormalNoise, Scales> scales, DensityFunction.NoiseHolder holder, double xzScale) {
        NormalNoise noise = holder.noise();
        if (noise != null) {
            scales.computeIfAbsent(noise, key -> new Scales(noise, holder.noiseData().value(), new TreeSet<>()))
                    .ascending().add(xzScale);
        }
    }

    private static double[] frequencies(NormalNoise.NoiseParameters parameters) {
        List<Double> frequencies = new ArrayList<>();
        for (int i = 0; i < parameters.amplitudes().size(); i++) {
            if (parameters.amplitudes().getDouble(i) != 0.0) {
                double frequency = Math.pow(2.0, parameters.firstOctave() + i);
                frequencies.add(frequency);
                frequencies.add(frequency * NoiseConstants.SECOND_LAYER_DETUNE);
            }
        }

        return frequencies.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static boolean isColliding(Span span, SortedSet<Double> scales, double[] frequencies) {
        for (double frequency : frequencies) {
            Set<Object> lattices = new HashSet<>();
            for (double scale : scales) {
                lattices.add(span.latticeCells(scale * frequency));
            }

            if (lattices.size() < scales.size()) {
                return true;
            }
        }

        return false;
    }

    private static Double2DoubleMap rungs(Span span, SortedSet<Double> ascending, double lowestFrequency) {
        Double2DoubleOpenHashMap rungs = new Double2DoubleOpenHashMap();
        long previous = 0L;
        for (double scale : ascending) {
            long cells = Math.max(span.rungCells(scale * lowestFrequency), previous + 1L);
            rungs.put(scale, cells / (span.rungBlocks() * lowestFrequency));
            previous = cells;
        }

        return Double2DoubleMaps.unmodifiable(rungs);
    }

    private static double lowestFrequency(double[] frequencies) {
        double lowest = Double.POSITIVE_INFINITY;
        for (double frequency : frequencies) {
            lowest = Math.min(lowest, frequency);
        }

        return lowest;
    }

    private record Scales(NormalNoise noise, NormalNoise.NoiseParameters parameters, SortedSet<Double> ascending) {
    }
}
