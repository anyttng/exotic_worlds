package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.SeamCommandErrors;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.commands.arguments.coordinates.WorldCoordinates;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

@Mixin(WorldCoordinates.class)
public class CommandCoordinatesMixin {
    @Shadow
    @Final
    private WorldCoordinate x;

    @Shadow
    @Final
    private WorldCoordinate z;

    @Inject(method = "getPosition", at = @At("HEAD"))
    private void exotic_worlds$refuseCoordinateOutsideWorld(CommandSourceStack source, CallbackInfoReturnable<Vec3> cir)
            throws CommandSyntaxException {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(source.getLevel());
        if (fold == null) {
            return;
        }

        SeamCommandErrors.requireInsideWorld(fold, Direction.Axis.X, this.x);
        SeamCommandErrors.requireInsideWorld(fold, Direction.Axis.Z, this.z);
    }
}
