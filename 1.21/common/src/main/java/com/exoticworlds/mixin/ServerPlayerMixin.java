package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.SeamTravelHolder;
import com.exoticworlds.accessors.TrackedEntityRefresher;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.level.SeamRespawnData;
import com.exoticworlds.engine.net.ClientAnchorSync;
import com.exoticworlds.engine.net.WorldShapeSync;
import com.exoticworlds.engine.seam.SeamAim;
import com.exoticworlds.engine.seam.circumnavigation.CircumnavigationTracker;
import com.exoticworlds.engine.seam.circumnavigation.SeamTravel;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin implements SeamTravelHolder {
    @Unique
    private static final String TRAVEL_KEY = ExoticWorlds.MODID + ":travel";

    @Unique
    private static final String PLAYER_TICK = "Lnet/minecraft/world/entity/player/Player;tick()V";

    @Unique
    private @Nullable SeamTravel exotic_worlds$travel;

    @Override
    public SeamTravel exotic_worlds$getTravel() {
        if (this.exotic_worlds$travel == null) {
            this.exotic_worlds$travel = new SeamTravel();
        }

        return this.exotic_worlds$travel;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void exotic_worlds$readTravel(CompoundTag tag, CallbackInfo ci) {
        Tag travel = tag.get(TRAVEL_KEY);
        if (travel != null) {
            SeamTravel.CODEC.parse(NbtOps.INSTANCE, travel).result().ifPresent(this.exotic_worlds$getTravel()::copyFrom);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void exotic_worlds$writeTravel(CompoundTag tag, CallbackInfo ci) {
        SeamTravel.CODEC.encodeStart(NbtOps.INSTANCE, this.exotic_worlds$getTravel()).result()
                .ifPresent(travel -> tag.put(TRAVEL_KEY, travel));
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void exotic_worlds$carryTravelThroughRespawn(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo ci) {
        this.exotic_worlds$getTravel().copyFrom(((SeamTravelHolder) oldPlayer).exotic_worlds$getTravel());
    }

    @ModifyVariable(method = "setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V",
            at = @At("HEAD"), argsOnly = true)
    private @Nullable BlockPos exotic_worlds$storeRespawnInsideBounds(@Nullable BlockPos respawnPos,
            @Local(argsOnly = true) ResourceKey<Level> respawnDimension) {
        if (respawnPos == null) {
            return null;
        }

        MinecraftServer server = ((ServerPlayer) (Object) this).getServer();
        ServerLevel level = server == null ? null : server.getLevel(respawnDimension);
        if (level == null) {
            return respawnPos;
        }

        return SeamRespawnData.insideBounds(level, respawnPos);
    }

    @WrapMethod(method = "indicateDamage")
    private void exotic_worlds$hurtDirThroughSeam(double xd, double zd, Operation<Void> original) {
        Vec3 direction = SeamAim.foldDelta((ServerPlayer) (Object) this, xd, zd);
        original.call(direction.x, direction.z);
    }

    @Inject(method = "changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;",
            at = @At("TAIL"))
    private void exotic_worlds$sendBoundsOnDimensionChange(DimensionTransition transition,
            CallbackInfoReturnable<@Nullable Entity> cir, @Local(ordinal = 1) ServerLevel oldLevel) {
        WorldShapeSync.sendOnLevelChange((ServerPlayer) (Object) this, oldLevel);
    }

    @Inject(method = "doTick", at = @At(value = "INVOKE", target = PLAYER_TICK, shift = At.Shift.AFTER))
    private void exotic_worlds$refreshClientAnchors(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        ClientAnchorSync.refresh(player);
    }

    @Inject(method = "doTick", at = @At(value = "INVOKE", target = PLAYER_TICK, shift = At.Shift.AFTER))
    private void exotic_worlds$sampleTravel(CallbackInfo ci) {
        CircumnavigationTracker.sample((ServerPlayer) (Object) this);
    }

    @Inject(method = "updateOptions", at = @At("HEAD"))
    private void exotic_worlds$captureRequestedViewDistance(ClientInformation information, CallbackInfo ci,
            @Share("oldViewDistance") LocalIntRef oldViewDistance) {
        oldViewDistance.set(((ServerPlayer) (Object) this).requestedViewDistance());
    }

    @Inject(method = "updateOptions", at = @At("TAIL"))
    private void exotic_worlds$refreshTrackingOnViewChange(ClientInformation information, CallbackInfo ci,
            @Share("oldViewDistance") LocalIntRef oldViewDistance) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.connection == null || oldViewDistance.get() == player.requestedViewDistance()) {
            return;
        }

        WorldFold fold = WorldLoopAttachments.getWrappedFold(player.level());
        if (fold == null) {
            return;
        }

        TrackedEntityRefresher refresher =
                (TrackedEntityRefresher) (Object) player.serverLevel().getChunkSource().chunkMap;
        refresher.exotic_worlds$refreshTrackedEntities(player);
    }

    @WrapMethod(method = "isReachableBedBlock")
    private boolean exotic_worlds$bedReachThroughSeam(BlockPos bedBlockPos, Operation<Boolean> original) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        WorldFold fold = WorldLoopAttachments.getWrappedFold(player.level());
        if (fold == null) {
            return original.call(bedBlockPos);
        }

        return original.call(fold.nearestCopy(player.blockPosition(), bedBlockPos));
    }
}
