package com.exoticworlds.shape.cuboid.model;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.shape.StemTerrain;

record CuboidShapeReport(CuboidShape shape) implements ShapeReport {
    private static final String IDENTIFICATION = "CUBOID";

    @Override
    public String describe() {
        return "identification=" + IDENTIFICATION + " " + describeSize();
    }

    @Override
    public String describeSize() {
        return "a=" + WorldLoopSizes.describe(shape.aChunks())
                + " b=" + WorldLoopSizes.describe(shape.bChunks())
                + " c=" + WorldLoopSizes.describe(shape.cChunks());
    }

    @Override
    public List<Note> getNotes(StemTerrain dimension, @Nullable ShapeModel overworld) {
        return List.of();
    }

    @Override
    public String describeUnderived(DerivedDimension dimension) {
        return "the overworld's cuboid derives no shape for another dimension";
    }
}
