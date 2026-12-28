package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RopeAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.content.steelcable.SteelCableStrandDriver;

import net.minecraft.server.level.ServerLevel;

@Mixin(value = SteelCableStrandDriver.class, remap = false)
public abstract class SteelCableStrandDriverMixin {
    @ModifyExpressionValue(method = "driveStrand", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/lycoris/loconautics/common/strand/StrandEndpoints;worldPoint("
                    + "Lnet/minecraft/server/level/ServerLevel;Ldev/ryanhcode/sable/api/sublevel/SubLevelContainer;"
                    + "Ljava/util/UUID;Lnet/minecraft/core/BlockPos;)Lorg/joml/Vector3d;"))
    private static @Nullable Vector3d exotic_worlds$secondEndNearestToFirst(@Nullable Vector3d second,
            @Local(argsOnly = true) ServerLevel level, @Local @Nullable Vector3d first) {
        return first == null || second == null ? second : RopeAnchors.seatBeside(level, first, second);
    }
}
