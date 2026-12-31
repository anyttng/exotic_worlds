package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.uber.nullaway.annotations.Initializer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.animal.Bee;

@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeEnterHiveGoal")
public class BeeEnterHiveGoalMixin {
    // Taken from the constructor rather than shadowed off the goal's outer reference. That reference is javac's
    // this$0 — an artefact of the language, not a member any mapping set names — so on a loader that remaps the game
    // there is nothing to remap it to, and the shadow resolves to nothing at apply time. The constructor argument is
    // an ordinary parameter of an ordinary method, which every mapping set does carry.
    @Unique
    private Bee exotic_worlds$bee;

    @Initializer
    @Inject(method = "<init>(Lnet/minecraft/world/entity/animal/Bee;)V", at = @At("TAIL"))
    private void exotic_worlds$captureBee(Bee bee, CallbackInfo ci) {
        this.exotic_worlds$bee = bee;
    }

    @WrapOperation(
            method = "canBeeUse",
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN))
    private boolean exotic_worlds$hiveEntranceThroughSeam(BlockPos hivePos, Position bodyPosition, double distanceBlocks,
            Operation<Boolean> original) {
        return original.call(hivePos, SeamRange.towardCenterOf(this.exotic_worlds$bee, hivePos, bodyPosition), distanceBlocks);
    }
}
