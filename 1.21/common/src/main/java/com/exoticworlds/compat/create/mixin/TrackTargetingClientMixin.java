package com.exoticworlds.compat.create.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.trains.track.TrackTargetingClient;
import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.client.CreateClientFrame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;

@Mixin(value = TrackTargetingClient.class, remap = false)
public class TrackTargetingClientMixin {
    @WrapOperation(method = "clientTick",
            at = @At(value = "INVOKE",
                    target = InjectionTargets.ITEM_STACK_GET))
    private static @Nullable Object exotic_worlds$dropUnheldTrack(ItemStack stack, DataComponentType<?> component,
            Operation<Object> original) {
        Object value = original.call(stack, component);
        if (component != AllDataComponents.TRACK_TARGETING_ITEM_SELECTED_POS
                || !(value instanceof BlockPos selected)) {
            return value;
        }

        return CreateClientFrame.heldInViewerFrame(selected);
    }
}
