package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.lightningarrow.LightningArrowEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = LightningArrowEntity.class, remap = false)
public abstract class LightningArrowEntityMixin {
    private static final String FLIGHT_POINT =
            "Ljp/aquafactory/apprenticecodex/spell/lightningarrow/LightningArrowFlight;point(D)Lnet/minecraft/world/phys/Vec3;";

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = FLIGHT_POINT, ordinal = 1))
    private Vec3 exotic_worlds$stepEndBesideArrow(Vec3 end) {
        Entity arrow = (Entity) (Object) this;
        return SeamRange.toward(arrow, arrow.position(), end);
    }
}
