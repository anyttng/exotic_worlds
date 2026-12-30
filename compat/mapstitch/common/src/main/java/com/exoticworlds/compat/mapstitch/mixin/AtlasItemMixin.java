package com.exoticworlds.compat.mapstitch.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.map.AtlasCenterSeat;
import com.exoticworlds.compat.mapstitch.MapStitchLineInjectionTargets;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import me.pajic.mapstitch.item.AtlasItem;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

@Mixin(AtlasItem.class)
public class AtlasItemMixin {
    @ModifyExpressionValue(
            method = {"inventoryTick", MapStitchLineInjectionTargets.INVENTORY_TICK_FABRIC, "updateActiveMap"},
            at = @At(value = "FIELD", target = InjectionTargets.MAP_ITEM_SAVED_DATA_CENTER_X,
                    opcode = Opcodes.GETFIELD, ordinal = 0))
    private int exotic_worlds$centerXNearOwner(int centerX, @Local MapItemSavedData data,
            @Local(argsOnly = true) Entity owner) {
        return AtlasCenterSeat.toward(Direction.Axis.X, data, owner.getBlockX(), owner.getBlockZ());
    }

    @ModifyExpressionValue(
            method = {"inventoryTick", MapStitchLineInjectionTargets.INVENTORY_TICK_FABRIC, "updateActiveMap"},
            at = @At(value = "FIELD", target = InjectionTargets.MAP_ITEM_SAVED_DATA_CENTER_Z,
                    opcode = Opcodes.GETFIELD, ordinal = 0))
    private int exotic_worlds$centerZNearOwner(int centerZ, @Local MapItemSavedData data,
            @Local(argsOnly = true) Entity owner) {
        return AtlasCenterSeat.toward(Direction.Axis.Z, data, owner.getBlockX(), owner.getBlockZ());
    }
}
