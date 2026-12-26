package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.MoveCheckpoints;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.SeamMove;
import com.exoticworlds.engine.seam.SeamStep;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerPlayerMoveMixin {
    @Shadow
    public ServerPlayer player;

    @Unique
    private boolean exotic_worlds$isTurnOnly;

    @WrapOperation(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;"
                            + InjectionTargets.SERVER_GAME_PACKET_LISTENER_HANDLE_PLAYER_MOVE))
    private void exotic_worlds$markTurnOnly(ServerGamePacketListenerImpl listener, double requestedX,
            double requestedY, double requestedZ, float requestedYRot, float requestedXRot, boolean isOnGround,
            boolean hasHorizontalCollision, Operation<Void> original,
            @Local(argsOnly = true) ServerboundMovePlayerPacket packet) {
        this.exotic_worlds$isTurnOnly = !packet.hasPosition();
        try {
            original.call(listener, requestedX, requestedY, requestedZ, requestedYRot, requestedXRot, isOnGround,
                    hasHorizontalCollision);
        } finally {
            this.exotic_worlds$isTurnOnly = false;
        }
    }

    @WrapOperation(
            method = InjectionTargets.SERVER_GAME_PACKET_LISTENER_HANDLE_PLAYER_MOVE,
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.SERVER_GAME_PACKET_LISTENER_CLAMP_HORIZONTAL,
                    ordinal = 0))
    private double exotic_worlds$continuousX(double requestedX, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 2) double requestedZ,
            @Share(namespace = "exotic_worlds", value = "continuous") LocalRef<SeamStep> continuous) {
        double clampedX = original.call(requestedX);
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.player.level());
        if (fold == null) {
            return clampedX;
        }

        SeamStep step = SeamMove.player(this.player, (MoveCheckpoints) this, fold, clampedX, original.call(requestedZ),
                !this.exotic_worlds$isTurnOnly);
        continuous.set(step);
        return step == null ? clampedX : step.to().x;
    }
}
