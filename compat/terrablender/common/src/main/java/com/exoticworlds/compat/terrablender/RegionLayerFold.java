package com.exoticworlds.compat.terrablender;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.worldgen.FoldCompression;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.QuartPos;

public record RegionLayerFold(PeriodicFold fold, int topDepth, double factor, LayerAxis x, LayerAxis z,
        TranslationLattice quarts) {
    public static RegionLayerFold of(PeriodicFold fold, int topDepth, double factor) {
        TranslationLattice lattice = fold.getBlockLattice();
        return new RegionLayerFold(fold, topDepth, factor,
                LayerAxis.of(lattice.getX(), topDepth, factor),
                LayerAxis.of(lattice.getZ(), topDepth, factor),
                lattice.scaledDownByBits(QuartPos.BITS));
    }

    static @Nullable RegionLayerFold resolve(@Nullable RegionLayerFold cached, WorldFold fold, int topDepth) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null) {
            return null;
        }

        return cached != null && cached.fold == periodic && cached.topDepth == topDepth
                ? cached
                : of(periodic, topDepth, FoldCompression.of(periodic));
    }

    public int foldX(int depth, int coordX, int coordZ) {
        return depth == this.topDepth
                ? this.x.toVirtual(this.quarts.rectangleX(coordX, coordZ))
                : this.x.fold(coordX, this.topDepth - depth);
    }

    public int foldZ(int depth, int coordZ) {
        return depth == this.topDepth
                ? this.z.toVirtual(coordZ)
                : this.z.fold(coordZ, this.topDepth - depth);
    }

    public record LayerAxis(boolean isLooped, double factor, int lapQuarts, int min, int scaledLap, int origin, int interior,
            int strip, int stripCells, int cell, int virtualLap) {
        static LayerAxis unbounded(double factor) {
            return new LayerAxis(false, factor, 0, 0, 0, 0, 0, 0, 0, 1, 0);
        }

        static LayerAxis of(WrapDomain blocks, int topDepth, double factor) {
            if (!blocks.isLooped()) {
                return unbounded(factor);
            }

            int cell = 1 << topDepth;
            int lapQuarts = QuartPos.fromBlock(blocks.domainLength);
            int min = QuartPos.fromBlock(blocks.lowerBound);
            int scaledLap = Math.max(1, (int) Math.round(lapQuarts * factor));
            int origin = Math.ceilDiv(min, cell) * cell;
            int interior = Math.max(0, Math.floorDiv(min + scaledLap, cell) * cell - origin);
            int strip = scaledLap - interior;
            int stripCells = strip == 0 ? 0 : Math.max(interior == 0 ? 1 : 0, (strip + cell / 2) / cell);
            int virtualLap = interior + stripCells * cell;
            return new LayerAxis(true, factor, lapQuarts, min, scaledLap, origin, interior, strip, stripCells, cell,
                    virtualLap);
        }

        int toVirtual(int quart) {
            if (!this.isLooped) {
                return (int) Math.floor(quart * this.factor);
            }

            int scaled = this.min + (int) ((long) Math.floorMod(quart - this.min, this.lapQuarts) * this.scaledLap / this.lapQuarts);
            int offset = Math.floorMod(scaled - this.origin, this.scaledLap);
            if (this.strip == 0) {
                return this.origin + offset;
            }

            int stretchedStart = this.stripCells > 0 ? this.interior : this.interior - this.cell;
            if (offset < stretchedStart) {
                return this.origin + offset;
            }

            long rawSpan = (long) this.scaledLap - stretchedStart;
            long virtualSpan = (long) this.virtualLap - stretchedStart;
            return this.origin + stretchedStart + (int) ((offset - stretchedStart) * virtualSpan / rawSpan);
        }

        int fold(int coord, int shift) {
            if (!this.isLooped) {
                return coord;
            }

            int start = this.origin >> shift;
            return start + Math.floorMod(coord - start, this.virtualLap >> shift);
        }
    }
}
