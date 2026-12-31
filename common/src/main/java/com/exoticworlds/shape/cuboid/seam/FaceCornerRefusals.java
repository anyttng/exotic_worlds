package com.exoticworlds.shape.cuboid.seam;

import java.util.Optional;

import com.exoticworlds.engine.mechanics.CommandRefusals;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

public record FaceCornerRefusals(CuboidFold fold) implements CommandRefusals {
    private static final Dynamic2CommandExceptionType POSITION_OUTSIDE_FACES = new Dynamic2CommandExceptionType(
            (x, z) -> Component.translatableEscape("argument.exotic_worlds.pos.outside_faces", x, z));

    private static final SimpleCommandExceptionType REGION_OVER_CORNER = new SimpleCommandExceptionType(
            Component.translatable("commands.exotic_worlds.region.over_corner"));

    @Override
    public Optional<CommandSyntaxException> refusePoint(double x, double z) {
        return this.fold.isOver(new Vec3(x, 0.0, z))
                ? Optional.of(POSITION_OUTSIDE_FACES.create(Mth.lfloor(x), Mth.lfloor(z)))
                : Optional.empty();
    }

    @Override
    public Optional<CommandSyntaxException> refuseRegion(BoundingBox region) {
        return this.fold.isCoveringEmptyCorner(region) ? Optional.of(REGION_OVER_CORNER.create()) : Optional.empty();
    }
}
