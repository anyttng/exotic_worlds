package com.exoticworlds.shape.flat.model;

import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.google.common.math.IntMath;
import com.google.common.math.LongMath;

import net.minecraft.core.Direction;
import net.minecraft.world.level.dimension.LevelStem;

record FlatShapeReport(FlatShape shape) implements ShapeReport {
    @Override
    public String describe() {
        WorldLoopBounds bounds = shape.bounds();
        return "identification=" + shape.getIdentification()
                + " x=" + bounds.x().getSpanText() + " z=" + bounds.z().getSpanText() + " chunks, "
                + describeSize()
                + skew(shape);
    }

    @Override
    public String describeSize() {
        return widths(shape.bounds());
    }

    @Override
    public List<Note> getNotes(StemTerrain dimension, @Nullable ShapeModel overworld) {
        Note netherScale = dimension.stem() == LevelStem.NETHER && overworld instanceof FlatShape flat
                ? netherScaleNote(flat, shape)
                : Note.NONE;
        Note endWidth = dimension.isEndTerrain() ? endWidthNote(shape.bounds()) : Note.NONE;
        return Stream.of(netherScale, endWidth).filter(note -> !note.equals(Note.NONE)).toList();
    }

    @Override
    public String describeUnderived(DerivedDimension dimension) {
        return "coordinate scale " + dimension.coordinateScale()
                + " derives no whole-chunk width in range or whole-chunk skew from the overworld's "
                + describeSize() + skew(shape);
    }

    private static String widths(WorldLoopBounds bounds) {
        if (bounds.isSquare()) {
            return "width " + WorldLoopSizes.describe(bounds.getWidthChunks(Direction.Axis.X));
        }

        StringBuilder widths = new StringBuilder("width");
        if (bounds.x() instanceof AxisBounds.Looped xLooped) {
            widths.append(" x=").append(WorldLoopSizes.describe(xLooped.getWidthChunks()));
        }

        if (bounds.z() instanceof AxisBounds.Looped zLooped) {
            widths.append(" z=").append(WorldLoopSizes.describe(zLooped.getWidthChunks()));
        }

        return widths.toString();
    }

    private static String skew(FlatShape shape) {
        return shape.skewChunks() == FlatShape.NO_SKEW ? "" : ", skew " + shape.skewChunks() + " chunks";
    }

    private static Note netherScaleNote(FlatShape overworld, FlatShape nether) {
        Note skew = netherSkewNote(overworld, nether);
        return skew.isBroken() ? skew : new Note(false, netherScaleText(overworld.bounds(), nether.bounds()));
    }

    static Note netherSkewNote(FlatShape overworld, FlatShape nether) {
        if (!hasSharedLoop(overworld.bounds(), nether.bounds(), Direction.Axis.X)) {
            return Note.NONE;
        }

        long overworldWidthChunks = overworld.bounds().getWidthChunks(Direction.Axis.X);
        long netherWidthChunks = nether.bounds().getWidthChunks(Direction.Axis.X);
        long overworldSkewChunks = overworld.skewChunks();
        long netherSkewChunks = nether.skewChunks();
        if (Math.floorMod(overworldSkewChunks * netherWidthChunks - netherSkewChunks * overworldWidthChunks, overworldWidthChunks * netherWidthChunks)
                == 0) {
            return Note.NONE;
        }

        return new Note(true, ", BROKEN nether skew: an overworld of " + overworldWidthChunks + " chunks skewed by "
                + overworldSkewChunks + " chunks needs a nether of " + netherWidthChunks + " chunks skewed by "
                + fraction(overworldSkewChunks * netherWidthChunks, overworldWidthChunks) + " chunks, not " + netherSkewChunks
                + ", so portals will not line up across the Z seam");
    }

    static String netherScaleText(WorldLoopBounds overworld, WorldLoopBounds nether) {
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            if (hasSharedLoop(overworld, nether, axis)) {
                int netherWidthChunks = nether.getWidthChunks(axis);
                int overworldWidthChunks = overworld.getWidthChunks(axis);
                int common = IntMath.gcd(netherWidthChunks, overworldWidthChunks);
                return ", scale " + netherWidthChunks / common + ":" + overworldWidthChunks / common;
            }
        }

        return "";
    }

    private static String fraction(long numerator, long denominator) {
        long common = LongMath.gcd(Math.abs(numerator), denominator);
        return denominator == common ? Long.toString(numerator / common)
                : numerator / common + "/" + denominator / common;
    }

    static Note endWidthNote(WorldLoopBounds end) {
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            if (end.isLooped(axis) && end.getWidthChunks(axis) < WorldLoopSizes.END_MIN_WIDTH_CHUNKS) {
                return new Note(true, ", BROKEN End width on the " + axis.getName() + " axis: "
                        + WorldLoopSizes.describe(end.getWidthChunks(axis)) + " is under the "
                        + WorldLoopSizes.describe(WorldLoopSizes.END_MIN_WIDTH_CHUNKS)
                        + " the outer islands need, so no end cities and no elytra");
            }
        }

        return Note.NONE;
    }

    private static boolean hasSharedLoop(WorldLoopBounds overworld, WorldLoopBounds nether, Direction.Axis axis) {
        return overworld.isLooped(axis) && nether.isLooped(axis);
    }
}
