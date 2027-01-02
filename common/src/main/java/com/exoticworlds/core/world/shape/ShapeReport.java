package com.exoticworlds.core.world.shape;

import java.util.List;

import org.jspecify.annotations.Nullable;

public interface ShapeReport {
    record Note(boolean isBroken, String text) {
        public static final Note NONE = new Note(false, "");
    }

    String describe();

    String describeSize();

    List<Note> getNotes(StemTerrain dimension, @Nullable ShapeModel overworld);

    String describeUnderived(DerivedDimension dimension);
}
