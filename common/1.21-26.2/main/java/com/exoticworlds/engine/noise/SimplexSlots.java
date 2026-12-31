package com.exoticworlds.engine.noise;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class SimplexSlots {
    @SuppressWarnings("ArrayRecordComponent")
    private record Octaves(double scale, WorldFold fold, @Nullable SimplexField[] fields) {
    }

    private volatile Octaves[] held = new Octaves[0];

    public @Nullable SimplexField[] getFields(WorldFold fold, double scale, double highestInputFactor,
            @Nullable SimplexNoise[] levels) {
        for (Octaves octaves : this.held) {
            if (Double.compare(octaves.scale(), scale) == 0 && octaves.fold() == fold) {
                return octaves.fields();
            }
        }

        return this.built(fold, scale, highestInputFactor, levels);
    }

    private synchronized @Nullable SimplexField[] built(WorldFold fold, double scale, double highestInputFactor,
            @Nullable SimplexNoise[] levels) {
        ShapeNoise shapeNoise = ShapeMechanics.of(fold).getNoise();
        @Nullable SimplexField[] fields = new SimplexField[levels.length];
        double factor = highestInputFactor;
        for (int i = 0; i < levels.length; i++) {
            SimplexNoise level = levels[i];
            if (level != null) {
                fields[i] = shapeNoise.createSimplexField(scale * factor, level);
            }

            factor /= 2.0;
        }

        this.held = with(this.held, new Octaves(scale, fold, fields));
        return fields;
    }

    private static Octaves[] with(Octaves[] current, Octaves entry) {
        int index = indexOf(current, entry.scale());
        Octaves[] next = index < 0 ? Arrays.copyOf(current, current.length + 1) : current.clone();
        next[index < 0 ? current.length : index] = entry;
        return next;
    }

    private static int indexOf(Octaves[] slots, double scale) {
        for (int i = 0; i < slots.length; i++) {
            if (Double.compare(slots[i].scale(), scale) == 0) {
                return i;
            }
        }

        return -1;
    }
}
