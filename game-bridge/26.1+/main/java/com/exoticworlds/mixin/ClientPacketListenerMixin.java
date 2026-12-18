package com.exoticworlds.mixin;

import java.util.Map;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.engine.client.SyncedTagFold;
import com.exoticworlds.engine.level.PublishedShapes;
import com.exoticworlds.engine.net.ComponentPositions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "clearLevel", at = @At("RETURN"))
    private void exotic_worlds$forgetWhatTheServerPublished(CallbackInfo ci) {
        PublishedShapes.clear();
        HeldChunkSeats.client().clear();
        SyncedTagFold.declare(Map.of());
        ComponentPositions.declare(Set.of());
    }

    @WrapOperation(
            method = "lambda$handleBlockEntityData$0",
            at = @At(value = "INVOKE", target = InjectionTargets.TAG_VALUE_INPUT_CREATE))
    private ValueInput exotic_worlds$seatSyncedPositions(ProblemReporter reporter,
            @Coerce HolderGetter.Provider registries, CompoundTag tag, Operation<ValueInput> original, @Local(argsOnly = true) BlockEntity blockEntity) {
        return original.call(reporter, registries, SyncedTagFold.inFrameOf(blockEntity, tag));
    }
}
