package com.exoticworlds.compat.loconautics.mixin;

import java.util.List;
import java.util.UUID;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.HeldKnot;
import com.exoticworlds.compat.loconautics.HeldKnotHolder;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.strand.StrandKnotGrab;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = StrandKnotGrab.class, remap = false)
public abstract class StrandKnotGrabMixin implements HeldKnotHolder {
    @Unique
    private static final String REQUEST_FIELD = "Lcom/lycoris/loconautics/common/strand/StrandKnotGrab;request:"
            + "Lcom/lycoris/loconautics/common/strand/StrandKnotGrab$Request;";

    @Shadow
    private int index;

    @Shadow
    @Final
    private List<Vector3d> previous;

    @Unique
    private volatile @Nullable HeldKnot exotic_worlds$heldKnot;

    @Shadow
    public abstract boolean idle();

    @Override
    public @Nullable HeldKnot exotic_worlds$getHeldKnot() {
        return idle() ? null : this.exotic_worlds$heldKnot;
    }

    @Inject(method = "request", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = REQUEST_FIELD))
    private void exotic_worlds$rememberKnot(UUID player, int knotIndex, float range, CallbackInfo callback) {
        this.exotic_worlds$heldKnot = new HeldKnot(player, knotIndex, range);
    }

    @Inject(method = "stop", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD, target = REQUEST_FIELD))
    private void exotic_worlds$forgetKnot(UUID player, CallbackInfo callback) {
        this.exotic_worlds$heldKnot = null;
    }

    @ModifyExpressionValue(method = {"tickAndReportRelease", "goal"},
            at = @At(value = "INVOKE", target = InjectionTargets.PLAYER_GET_EYE_POSITION))
    private Vec3 exotic_worlds$eyeNearestToKnot(Vec3 eye, @Local Player player) {
        return RailAnchors.nearestCopy(player.level(), this.previous.get(this.index), eye);
    }
}
