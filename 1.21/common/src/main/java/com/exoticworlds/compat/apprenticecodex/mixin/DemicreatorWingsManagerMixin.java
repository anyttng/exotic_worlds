package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.demicreatorwings.DemicreatorWingsCoreEntity;
import jp.aquafactory.apprenticecodex.spell.demicreatorwings.DemicreatorWingsManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = DemicreatorWingsManager.class, remap = false)
public abstract class DemicreatorWingsManagerMixin {
    @ModifyExpressionValue(method = "isInsideCoreArea", at = @At(value = "INVOKE",
            target = "Ljp/aquafactory/apprenticecodex/spell/demicreatorwings/DemicreatorWingsCoreEntity;getX()D"))
    private static double exotic_worlds$coreXBesidePlayer(double coreX, @Local(argsOnly = true) ServerPlayer player,
            @Local(argsOnly = true) DemicreatorWingsCoreEntity core) {
        return SeamRange.toward(core, player.position(), new Vec3(coreX, core.getY(), core.getZ())).x;
    }

    @ModifyExpressionValue(method = "isInsideCoreArea", at = @At(value = "INVOKE",
            target = "Ljp/aquafactory/apprenticecodex/spell/demicreatorwings/DemicreatorWingsCoreEntity;getZ()D"))
    private static double exotic_worlds$coreZBesidePlayer(double coreZ, @Local(argsOnly = true) ServerPlayer player,
            @Local(argsOnly = true) DemicreatorWingsCoreEntity core) {
        return SeamRange.toward(core, player.position(), new Vec3(core.getX(), core.getY(), coreZ)).z;
    }
}
