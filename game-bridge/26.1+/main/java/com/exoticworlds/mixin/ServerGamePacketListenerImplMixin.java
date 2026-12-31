package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.ClientPositionHolder;
import com.exoticworlds.accessors.MoveCheckpoints;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.net.ServerboundPacketFields;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.SeamMove;
import com.exoticworlds.engine.seam.SeamStep;
import com.exoticworlds.engine.seam.SeamTeleport;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import java.util.Set;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

@Mixin(ServerGamePacketListenerImpl.class)
public class ServerGamePacketListenerImplMixin implements ClientPositionHolder, MoveCheckpoints {
    @Unique
    private static final String TELEPORT = "teleport(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;)V";

    @Shadow
    public ServerPlayer player;

    // Keep this the last field with an initializer: mixin splices declaration initializers by line-number range.
    @Unique
    private final ClientPosition exotic_worlds$clientPosition = new ClientPosition();

    @Override
    public ClientPosition exotic_worlds$getClientPosition() {
        return this.exotic_worlds$clientPosition;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void exotic_worlds$seedMirror(MinecraftServer server, Connection connection, ServerPlayer player,
            CommonListenerCookie cookie, CallbackInfo ci) {
        ClientPosition.rebase(player);
    }

    @ModifyVariable(
            method = TELEPORT,
            at = @At("HEAD"),
            argsOnly = true)
    private PositionMoveRotation exotic_worlds$wrapTeleportDestination(PositionMoveRotation destination,
            @Local(argsOnly = true) Set<Relative> relatives) {
        return SeamTeleport.destination(this.player, destination, relatives);
    }

    @Inject(method = TELEPORT, at = @At("HEAD"))
    private void exotic_worlds$dropChunksBeforeTeleport(PositionMoveRotation destination, Set<Relative> relatives, CallbackInfo ci,
            @Share("dropped") LocalRef<SeamTeleport.Dropped> dropped) {
        dropped.set(SeamTeleport.dropBefore(this.player, destination, relatives));
    }

    @Inject(method = TELEPORT, at = @At("TAIL"))
    private void exotic_worlds$resendChunksAfterTeleport(PositionMoveRotation destination, Set<Relative> relatives, CallbackInfo ci,
            @Share("dropped") LocalRef<SeamTeleport.Dropped> dropped) {
        SeamTeleport.resendAfter(this.player, dropped.get());
    }

    @Shadow
    private double firstGoodX;

    @Shadow
    private double firstGoodZ;

    @Shadow
    private double lastGoodX;

    @Shadow
    private double lastGoodZ;

    @SuppressWarnings("UnusedVariable")
    @Shadow
    private double vehicleFirstGoodX;

    @SuppressWarnings("UnusedVariable")
    @Shadow
    private double vehicleFirstGoodZ;

    @SuppressWarnings("UnusedVariable")
    @Shadow
    private double vehicleLastGoodX;

    @SuppressWarnings("UnusedVariable")
    @Shadow
    private double vehicleLastGoodZ;

    @Override
    public Vec3 exotic_worlds$firstGood(double y) {
        return new Vec3(this.firstGoodX, y, this.firstGoodZ);
    }

    @Override
    public Vec3 exotic_worlds$lastGood(double y) {
        return new Vec3(this.lastGoodX, y, this.lastGoodZ);
    }

    @Override
    public void exotic_worlds$setGood(Vec3 first, Vec3 last) {
        this.firstGoodX = first.x;
        this.firstGoodZ = first.z;
        this.lastGoodX = last.x;
        this.lastGoodZ = last.z;
    }

    @Override
    public void exotic_worlds$setVehicleGood(Vec3 first, Vec3 last) {
        this.vehicleFirstGoodX = first.x;
        this.vehicleFirstGoodZ = first.z;
        this.vehicleLastGoodX = last.x;
        this.vehicleLastGoodZ = last.z;
    }

    @WrapOperation(
            method = InjectionTargets.SERVER_GAME_PACKET_LISTENER_HANDLE_PLAYER_MOVE,
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.SERVER_GAME_PACKET_LISTENER_CLAMP_HORIZONTAL,
                    ordinal = 1))
    private double exotic_worlds$continuousZ(double requestedZ, Operation<Double> original,
            @Share(namespace = "exotic_worlds", value = "continuous") LocalRef<SeamStep> continuous) {
        double clampedZ = original.call(requestedZ);
        SeamStep step = continuous.get();
        return step == null ? clampedZ : step.to().z;
    }

    @Inject(method = InjectionTargets.SERVER_GAME_PACKET_LISTENER_HANDLE_PLAYER_MOVE, at = @At("RETURN"))
    private void exotic_worlds$wrapIntoBounds(CallbackInfo ci,
            @Share(namespace = "exotic_worlds", value = "continuous") LocalRef<SeamStep> continuous) {
        SeamMove.playerIntoBounds(this.player, this, continuous.get());
    }

    @WrapOperation(
            method = "handleMoveVehicle",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.SERVER_GAME_PACKET_LISTENER_CLAMP_HORIZONTAL,
                    ordinal = 0))
    private double exotic_worlds$vehicleContinuousX(double clientX, Operation<Double> original,
            @Local(argsOnly = true) ServerboundMoveVehiclePacket packet,
            @Share("vehicleContinuous") LocalRef<SeamStep> continuous) {
        double clampedX = original.call(clientX);
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.player.level());
        if (fold == null) {
            return clampedX;
        }

        SeamStep step = SeamMove.vehicle(this.player, fold, clampedX,
                original.call(ServerboundPacketFields.getVehiclePosition(packet).z()));
        continuous.set(step);
        return step.to().x;
    }

    @WrapOperation(
            method = "handleMoveVehicle",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.SERVER_GAME_PACKET_LISTENER_CLAMP_HORIZONTAL,
                    ordinal = 1))
    private double exotic_worlds$vehicleContinuousZ(double clientZ, Operation<Double> original,
            @Share("vehicleContinuous") LocalRef<SeamStep> continuous) {
        double clampedZ = original.call(clientZ);
        SeamStep step = continuous.get();
        return step == null ? clampedZ : step.to().z;
    }

    @ModifyExpressionValue(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;getYRot(F)F",
                    ordinal = 1))
    private float exotic_worlds$playerYawInServerFrame(float clientYaw,
            @Local(argsOnly = true) ServerboundMovePlayerPacket packet) {
        return SeamMove.playerYaw(this.player, packet, clientYaw);
    }

    @ModifyExpressionValue(
            method = "handleMoveVehicle",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.MOVE_VEHICLE_PACKET_Y_ROT,
                    ordinal = 1))
    private float exotic_worlds$vehicleYawInServerFrame(float clientYaw,
            @Local(argsOnly = true) ServerboundMoveVehiclePacket packet) {
        return SeamMove.vehicleYaw(this.player, ServerboundPacketFields.getVehiclePosition(packet), clientYaw);
    }

    @ModifyExpressionValue(
            method = "handleUseItem",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.USE_ITEM_PACKET_Y_ROT))
    private float exotic_worlds$useYawInServerFrame(float clientYaw) {
        return SeamMove.heldYaw(this.player, clientYaw);
    }

    @Inject(method = "handleMoveVehicle", at = @At("RETURN"))
    private void exotic_worlds$wrapVehicleIntoBounds(ServerboundMoveVehiclePacket packet, CallbackInfo ci,
            @Share("vehicleContinuous") LocalRef<SeamStep> continuous) {
        SeamMove.vehicleIntoBounds(this.player, this, continuous.get());
    }
}
