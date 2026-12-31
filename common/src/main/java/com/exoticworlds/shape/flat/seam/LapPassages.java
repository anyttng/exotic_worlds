package com.exoticworlds.shape.flat.seam;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPassages;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.core.Direction;

public record LapPassages(List<LapPassage> laps) implements SeamPassages {
    private static final String LIST_SEPARATOR = ",";

    public static LapPassages of(TranslationLattice lattice) {
        List<LapPassage> laps = new ArrayList<>();
        if (lattice.getX().isLooped()) {
            laps.add(new LapPassage(Direction.Axis.X, lattice.getX().domainLength, 0));
        }

        if (lattice.getZ().isLooped()) {
            laps.add(new LapPassage(Direction.Axis.Z, lattice.getSkew(), lattice.getZ().domainLength));
        }

        return new LapPassages(List.copyOf(laps));
    }

    @Override
    public List<SeamPassage> getAll() {
        return List.copyOf(this.laps);
    }

    @Override
    public String describe() {
        String axes = this.laps.stream()
                .map(lap -> lap.axis().getName().toUpperCase(Locale.ROOT))
                .collect(Collectors.joining(LIST_SEPARATOR));
        String widths = this.laps.stream()
                .map(lap -> Integer.toString(lap.getWidthBlocks()))
                .collect(Collectors.joining(LIST_SEPARATOR));
        return "axis=" + axes + " width_blocks=" + widths;
    }

    @Override
    public String describeBroken(List<SeamPassage> broken) {
        return describe();
    }
}
