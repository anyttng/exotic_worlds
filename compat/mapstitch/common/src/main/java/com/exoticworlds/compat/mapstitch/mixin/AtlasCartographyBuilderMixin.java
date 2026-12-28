package com.exoticworlds.compat.mapstitch.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.map.AtlasCenterSeat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Direction;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

@Mixin(targets = "me.pajic.mapstitch.recipe.AtlasCartographyHandler$Builder")
public class AtlasCartographyBuilderMixin {
    @ModifyExpressionValue(
            method = "area",
            at = @At(value = "FIELD", target = InjectionTargets.MAP_ITEM_SAVED_DATA_CENTER_X,
                    opcode = Opcodes.GETFIELD))
    private int exotic_worlds$centerXInsideWorld(int centerX, @Local MapItemSavedData data) {
        return AtlasCenterSeat.insideWorld(Direction.Axis.X, data);
    }

    @ModifyExpressionValue(
            method = "area",
            at = @At(value = "FIELD", target = InjectionTargets.MAP_ITEM_SAVED_DATA_CENTER_Z,
                    opcode = Opcodes.GETFIELD))
    private int exotic_worlds$centerZInsideWorld(int centerZ, @Local MapItemSavedData data) {
        return AtlasCenterSeat.insideWorld(Direction.Axis.Z, data);
    }
}
