package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.capability.codexspelldata.spellstates.MantisLeapState;
import jp.aquafactory.apprenticecodex.spell.mantisleap.MantisLeapMovementEvent;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = MantisLeapMovementEvent.class, remap = false)
public abstract class MantisLeapMovementEventMixin {
    private static final String GET_TARGET_POSITION = "Ljp/aquafactory/apprenticecodex/spell/mantisleap/MantisLeapMovementEvent;"
            + "getTargetPosition(Ljp/aquafactory/apprenticecodex/capability/codexspelldata/spellstates/MantisLeapState;)"
            + "Lnet/minecraft/world/phys/Vec3;";

    private static final String CALCULATE_EASED_POSITION =
            "Ljp/aquafactory/apprenticecodex/spell/mantisleap/MantisLeapMovementEvent;calculateEasedPosition("
                    + "Ljp/aquafactory/apprenticecodex/capability/codexspelldata/spellstates/MantisLeapState;D)"
                    + "Lnet/minecraft/world/phys/Vec3;";

    @WrapOperation(method = {"onPlayerTick", "finalizeLeap"}, at = @At(value = "INVOKE", target = GET_TARGET_POSITION),
            require = 2)
    private static Vec3 exotic_worlds$targetBesidePlayer(MantisLeapState state, Operation<Vec3> original,
            @Local Player player) {
        return SeamRange.toward(player, player.position(), original.call(state));
    }

    @WrapOperation(method = "onPlayerTick", at = @At(value = "INVOKE", target = CALCULATE_EASED_POSITION))
    private static Vec3 exotic_worlds$stepBesidePlayer(MantisLeapState state, double progress,
            Operation<Vec3> original, @Local Player player) {
        return SeamRange.toward(player, player.position(), original.call(state, progress));
    }
}
