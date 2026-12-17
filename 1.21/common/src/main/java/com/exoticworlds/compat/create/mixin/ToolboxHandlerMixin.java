package com.exoticworlds.compat.create.mixin;

import java.util.Comparator;
import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.equipment.toolbox.ToolboxBlockEntity;
import com.simibubi.create.content.equipment.toolbox.ToolboxHandler;
import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.create.NearestToolboxSeat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ToolboxHandler.class, remap = false)
public class ToolboxHandlerMixin {
    @WrapOperation(method = "withinRange",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/equipment/toolbox/ToolboxHandler;"
                            + "distance(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;)D"))
    private static double exotic_worlds$foldToolboxRange(Vec3 location, BlockPos toolboxPos, Operation<Double> original,
            Player player, ToolboxBlockEntity box) {
        BlockPos folded = CreateSeamFold.nearestCopy(player.level(), BlockPos.containing(location), toolboxPos);
        return original.call(location, folded);
    }

    @ModifyArg(method = "getNearest", at = @At(value = "INVOKE", target = InjectionTargets.STREAM_FILTER, ordinal = 0))
    private static Predicate<BlockPos> exotic_worlds$seatNearestToolboxFilter(Predicate<BlockPos> original,
            @Local(argsOnly = true) LevelAccessor world, @Local(argsOnly = true) Player player) {
        return NearestToolboxSeat.seatFilter(original, world, player);
    }

    @ModifyArg(method = "getNearest", at = @At(value = "INVOKE", target = InjectionTargets.STREAM_SORTED))
    private static Comparator<BlockPos> exotic_worlds$seatNearestToolboxOrder(Comparator<BlockPos> original,
            @Local(argsOnly = true) LevelAccessor world, @Local(argsOnly = true) Player player) {
        return NearestToolboxSeat.seatOrder(original, world, player);
    }
}
