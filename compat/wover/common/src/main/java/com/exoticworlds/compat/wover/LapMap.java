package com.exoticworlds.compat.wover;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.worldgen.LapLattice;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;

public abstract class LapMap<T> {
    record Style(boolean areRowsShifted, double jitter, double warpCells, double warpRate, double subRatio,
            double subOdds, int subDraws) {
    }

    private static final int ODDS_SHIFT = 11;

    private static final double ODDS_SCALE = 0x1.0p-53;

    private static final int WARP_OCTAVES = 2;

    private static final long SUB_SALT = 0x632BE59BD9B4E019L;

    private static final long WARP_X_SALT = 0x2545F4914F6CDD1DL;

    private static final long WARP_Z_SALT = 0x5851F42D4C957F2DL;

    private final WorldFold fold;

    private final TranslationLattice lattice;

    private final double factor;

    private final LapGrid grid;

    private final Style style;

    private final LapSites sites;

    private final LapSites subSites;

    private final double xSubScale;

    private final double zSubScale;

    private final OpenSimplexStandIn warpX;

    private final OpenSimplexStandIn warpZ;

    private final LapPicker<T> picker;

    private final LapSiteCache<T> regions;

    private final LapSiteCache<T> subBiomes;

    private volatile @Nullable LapMapStack<T> stack;

    LapMap(WorldFold fold, double factor, LapGrid grid, Style style, long seed, LapPicker<T> picker) {
        this.fold = fold;
        this.lattice = LapLattice.ofBlocks(fold);
        this.factor = factor;
        this.grid = grid;
        this.style = style;
        this.picker = picker;
        this.sites = new LapSites(grid, style.areRowsShifted(), style.jitter(), seed);
        LapGrid subGrid = LapGrid.fit(this.lattice, grid.x().cellBlocks() / style.subRatio(),
                grid.z().cellBlocks() / style.subRatio(), style.areRowsShifted());
        this.subSites = new LapSites(subGrid, style.areRowsShifted(), style.jitter(), seed ^ SUB_SALT);
        this.xSubScale = finerScale(grid.x(), subGrid.x());
        this.zSubScale = finerScale(grid.z(), subGrid.z());
        this.warpX = new OpenSimplexStandIn(RandomSupport.mixStafford13(seed ^ WARP_X_SALT));
        this.warpZ = new OpenSimplexStandIn(RandomSupport.mixStafford13(seed ^ WARP_Z_SALT));
        this.regions = new LapSiteCache<>(grid.isBounded());
        this.subBiomes = new LapSiteCache<>(grid.isBounded());
    }

    public boolean isCovering(WorldFold fold) {
        return this.fold == fold;
    }

    public double toCompactRing(double center, double ring) {
        return center + (ring - center) / this.factor;
    }

    public T biomeAt(double blockX, double blockZ) {
        LapMapStack<T> stack = this.stack;
        return stack == null ? pickAt(blockX, blockZ) : stack.biomeAt(this, blockX, blockZ);
    }

    LapAxis getAxis(Direction.Axis axis) {
        return this.grid.getAxis(axis);
    }

    void joinStack(LapMapStack<T> stack) {
        this.stack = stack;
    }

    T pickAt(double blockX, double blockZ) {
        double u = this.grid.x().toLattice(this.lattice.rectangleX(blockX, blockZ));
        double v = this.grid.z().toLattice(blockZ);
        double warpedU = u + warp(this.warpX, u, v);
        double warpedV = v + warp(this.warpZ, u, v);
        LapSites.Site region = this.sites.nearest(warpedU, warpedV);
        T parent = this.regions.get(LapSiteCache.keyOf(region), () -> pickRegion(region));
        LapSites.Site sub = this.subSites.nearest(warpedU * this.xSubScale, warpedV * this.zSubScale);
        long subSeed = this.subSites.seedOf(sub);
        if ((subSeed >>> ODDS_SHIFT) * ODDS_SCALE >= this.style.subOdds()) {
            return parent;
        }

        long regionSeed = this.sites.seedOf(region);
        long key = RandomSupport.mixStafford13(LapSiteCache.keyOf(sub)) ^ LapSiteCache.keyOf(region);
        return this.subBiomes.get(key, () -> drawSubBiome(parent, randomFor(subSeed ^ regionSeed)));
    }

    private T drawSubBiome(T parent, WorldgenRandom random) {
        T sub = this.picker.subBiome().apply(parent, random);
        for (int draw = 1; draw < this.style.subDraws() && sub.equals(parent); draw++) {
            sub = this.picker.subBiome().apply(parent, random);
        }

        return sub;
    }

    private T pickRegion(LapSites.Site site) {
        return this.picker.pick().apply(randomFor(this.sites.seedOf(site)));
    }

    private double warp(OpenSimplexStandIn noise, double u, double v) {
        double xPeriod = this.grid.x().period();
        double zPeriod = this.grid.z().period();
        double result = 0.0;
        double rate = this.style.warpRate();
        double amplitude = this.style.warpCells();
        for (int octave = 0; octave < WARP_OCTAVES; octave++) {
            result += amplitude * noise.eval(u * rate, v * rate, xPeriod * rate, zPeriod * rate);
            rate *= 2.0;
            amplitude /= 2.0;
        }

        return result;
    }

    private static double finerScale(LapAxis coarse, LapAxis fine) {
        return coarse.isLooped() ? (double) fine.cells() / coarse.cells() : coarse.cellBlocks() / fine.cellBlocks();
    }

    private static WorldgenRandom randomFor(long seed) {
        return new WorldgenRandom(new LegacyRandomSource(seed));
    }
}
