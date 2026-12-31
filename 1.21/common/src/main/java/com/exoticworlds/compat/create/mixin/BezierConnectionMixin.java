package com.exoticworlds.compat.create.mixin;

import java.util.concurrent.atomic.AtomicReference;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.exoticworlds.compat.create.BezierCurveFold;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.core.fold.WorldFold;

import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = BezierConnection.class, remap = false)
public abstract class BezierConnectionMixin implements BezierCurveFold {
    @Shadow
    @Final
    public Couple<BlockPos> bePositions;

    @Shadow
    @Final
    public Couple<Vec3> starts;

    @Shadow
    @Final
    private AtomicReference<?> lazyRuntime;

    @Unique
    private @Nullable ResourceKey<Level> exotic_worlds$dimension;

    @Override
    public void exotic_worlds$foldCurve(@Nullable Level level, @Nullable ResourceKey<Level> dimension) {
        if (dimension != null) {
            this.exotic_worlds$dimension = dimension;
        }

        WorldFold fold = CreateSeamFold.getWrappedFold(level, this.exotic_worlds$dimension);
        if (fold == null) {
            return;
        }

        exotic_worlds$canonicalizeEnd(fold, true);
        exotic_worlds$canonicalizeEnd(fold, false);

        Vec3 ownerCenter = Vec3.atCenterOf(this.bePositions.getFirst());
        Vec3 rawNearEnd = this.starts.getFirst();
        Vec3 nearEnd = fold.nearestCopy(ownerCenter, rawNearEnd);
        if (nearEnd != rawNearEnd) {
            this.starts.setFirst(nearEnd);
        }

        Vec3 rawFarEnd = this.starts.getSecond();
        Vec3 farEnd = fold.nearestCopy(nearEnd, rawFarEnd);
        if (farEnd != rawFarEnd) {
            this.starts.setSecond(farEnd);
        }

        if (nearEnd != rawNearEnd || farEnd != rawFarEnd) {
            this.lazyRuntime.set(null);
        }
    }

    @Unique
    private void exotic_worlds$canonicalizeEnd(WorldFold fold, boolean isFirst) {
        BlockPos rawEnd = this.bePositions.get(isFirst);
        BlockPos end = fold.fold(rawEnd);
        if (end != rawEnd) {
            this.bePositions.set(isFirst, end);
        }
    }

    @Inject(method = "secondary", at = @At("RETURN"))
    private void exotic_worlds$foldSwappedCopy(CallbackInfoReturnable<BezierConnection> cir) {
        ((BezierCurveFold) cir.getReturnValue()).exotic_worlds$foldCurve(null, this.exotic_worlds$dimension);
    }

    @Inject(method = "clone()Lcom/simibubi/create/content/trains/track/BezierConnection;", at = @At("RETURN"))
    private void exotic_worlds$carryDimensionToCopy(CallbackInfoReturnable<BezierConnection> cir) {
        ((BezierCurveFold) cir.getReturnValue()).exotic_worlds$foldCurve(null, this.exotic_worlds$dimension);
    }
}
