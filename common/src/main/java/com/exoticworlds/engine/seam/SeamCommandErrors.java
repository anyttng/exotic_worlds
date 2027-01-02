package com.exoticworlds.engine.seam;

import java.util.Optional;
import java.util.OptionalDouble;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.AxisExtent;
import com.exoticworlds.engine.fold.SeamSpans;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class SeamCommandErrors {
    // Escaped as vanilla escapes its own dynamic errors: a non-Component argument makes TranslatableContents throw.
    private static final Dynamic3CommandExceptionType COORDINATE_OUTSIDE_WORLD = new Dynamic3CommandExceptionType(
            (coord, min, max) -> Component.translatableEscape(
                    "argument.exotic_worlds.pos.outside_world", coord, min, max));

    private static final SimpleCommandExceptionType REGION_ACROSS_SEAM = new SimpleCommandExceptionType(
            Component.translatable("commands.exotic_worlds.region.across_seam"));

    public static void requireInsideWorld(WorldFold fold, WorldCoordinate x, WorldCoordinate z)
            throws CommandSyntaxException {
        requireInsideWorld(fold, typedValueOf(x), typedValueOf(z));
    }

    private static OptionalDouble typedValueOf(WorldCoordinate coordinate) {
        return coordinate.isRelative() ? OptionalDouble.empty() : OptionalDouble.of(WorldCoordinates.getAbsoluteValue(coordinate));
    }

    public static void requireInsideWorld(WorldFold fold, OptionalDouble x, OptionalDouble z)
            throws CommandSyntaxException {
        if (x.isPresent()) {
            requireInsideExtent(fold, Direction.Axis.X, x.getAsDouble());
        }

        if (z.isPresent()) {
            requireInsideExtent(fold, Direction.Axis.Z, z.getAsDouble());
        }

        if (x.isPresent() && z.isPresent()) {
            Optional<CommandSyntaxException> refusal =
                    ShapeMechanics.of(fold).getCommandRefusals().refusePoint(x.getAsDouble(), z.getAsDouble());
            if (refusal.isPresent()) {
                throw refusal.get();
            }
        }
    }

    private static void requireInsideExtent(WorldFold fold, Direction.Axis axis, double coord)
            throws CommandSyntaxException {
        AxisExtent extent = fold.getExtentBlocks(axis);
        if (extent == null || !extent.isOutside(coord) || ForeignSpans.isForeign(fold, axis, coord)) {
            return;
        }

        throw COORDINATE_OUTSIDE_WORLD.create(blockOf(coord), extent.minBlock(), extent.maxBlock());
    }

    private static long blockOf(double coord) {
        return (long) Math.floor(coord);
    }

    public static @Nullable CommandSyntaxException refusalForAmbiguousRegion(
            @Nullable WorldFold fold, BoundingBox region) {
        if (fold == null) {
            return null;
        }

        Optional<CommandSyntaxException> refusal = ShapeMechanics.of(fold).getCommandRefusals().refuseRegion(region);
        if (refusal.isPresent()) {
            return refusal.get();
        }

        return SeamSpans.isCrossingSeam(fold, region) ? REGION_ACROSS_SEAM.create() : null;
    }

    public static void requireUnambiguousRegion(@Nullable WorldFold fold, BoundingBox region)
            throws CommandSyntaxException {
        CommandSyntaxException refusal = refusalForAmbiguousRegion(fold, region);
        if (refusal != null) {
            throw refusal;
        }
    }

    private SeamCommandErrors() {
    }
}
