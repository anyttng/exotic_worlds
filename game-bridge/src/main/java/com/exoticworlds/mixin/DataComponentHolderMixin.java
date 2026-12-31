package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.client.ComponentReadFold;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentType;

@Mixin(DataComponentHolder.class)
public interface DataComponentHolderMixin {
    @ModifyReturnValue(method = {"get", "getOrDefault"}, at = @At("RETURN"), require = 2)
    private @Nullable Object exotic_worlds$seatNamedPosition(@Nullable Object stored,
            @Local(argsOnly = true) DataComponentType<?> type) {
        return ComponentReadFold.seated(type, stored);
    }
}
