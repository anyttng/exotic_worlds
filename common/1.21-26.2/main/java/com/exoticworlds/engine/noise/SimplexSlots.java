package com.exoticworlds.engine.noise;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.cuboid.CuboidSimplexStandIn;
import com.exoticworlds.engine.noise.periodic.SimplexLattice;
import com.exoticworlds.mixin.SimplexNoiseAccessor;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class SimplexSlots {
    private interface Held {
        double scale();

        WorldFold fold();
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Octaves(double scale, WorldFold fold, SimplexLattice[] lattices) implements Held {
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record StandIns(double scale, WorldFold fold, CuboidSimplexStandIn[] standIns) implements Held {
    }

    private volatile Octaves[] held = new Octaves[0];

    private volatile StandIns[] heldStandIns = new StandIns[0];

    public SimplexLattice[] octaves(WorldFold fold, double scale, double highestInputFactor, int levels) {
        Octaves found = find(this.held, fold, scale);
        return found != null ? found.lattices() : this.built(fold, scale, highestInputFactor, levels);
    }

    public CuboidSimplexStandIn[] standIns(WorldFold fold, CuboidAtlas atlas, double scale, double highestInputFactor,
            SimplexNoise[] levels) {
        StandIns found = find(this.heldStandIns, fold, scale);
        return found != null ? found.standIns() : this.builtStandIns(fold, atlas, scale, highestInputFactor, levels);
    }

    private synchronized SimplexLattice[] built(WorldFold fold, double scale, double highestInputFactor, int levels) {
        SimplexLattice[] lattices = new SimplexLattice[levels];
        double factor = highestInputFactor;
        for (int i = 0; i < levels; i++) {
            lattices[i] = SimplexLattice.of(fold, scale * factor);
            factor /= 2.0;
        }

        this.held = with(this.held, new Octaves(scale, fold, lattices));
        return lattices;
    }

    private synchronized CuboidSimplexStandIn[] builtStandIns(WorldFold fold, CuboidAtlas atlas, double scale,
            double highestInputFactor, SimplexNoise[] levels) {
        CuboidSimplexStandIn[] standIns = new CuboidSimplexStandIn[levels.length];
        double factor = highestInputFactor;
        for (int i = 0; i < levels.length; i++) {
            SimplexNoise level = levels[i];
            if (level != null) {
                standIns[i] = CuboidSimplexStandIn.of(atlas, scale * factor,
                        ((SimplexNoiseAccessor) (Object) level).exotic_worlds$permutations());
            }

            factor /= 2.0;
        }

        this.heldStandIns = with(this.heldStandIns, new StandIns(scale, fold, standIns));
        return standIns;
    }

    private static <T extends Held> @Nullable T find(T[] held, WorldFold fold, double scale) {
        for (T entry : held) {
            if (Double.compare(entry.scale(), scale) == 0 && entry.fold() == fold) {
                return entry;
            }
        }

        return null;
    }

    private static <T extends Held> T[] with(T[] current, T entry) {
        int index = indexOf(current, entry.scale());
        T[] next = index < 0 ? Arrays.copyOf(current, current.length + 1) : current.clone();
        next[index < 0 ? current.length : index] = entry;
        return next;
    }

    private static int indexOf(Held[] slots, double scale) {
        for (int i = 0; i < slots.length; i++) {
            if (Double.compare(slots[i].scale(), scale) == 0) {
                return i;
            }
        }

        return -1;
    }
}
