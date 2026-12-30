package com.exoticworlds.engine.mechanics;

import java.util.Optional;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

public interface CommandRefusals {
    CommandRefusals NONE = new CommandRefusals() {
        @Override
        public Optional<CommandSyntaxException> refusePoint(double x, double z) {
            return Optional.empty();
        }

        @Override
        public Optional<CommandSyntaxException> refuseRegion(BoundingBox region) {
            return Optional.empty();
        }
    };

    Optional<CommandSyntaxException> refusePoint(double x, double z);

    Optional<CommandSyntaxException> refuseRegion(BoundingBox region);
}
