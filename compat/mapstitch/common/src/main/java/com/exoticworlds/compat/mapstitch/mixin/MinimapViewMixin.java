package com.exoticworlds.compat.mapstitch.mixin;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.mapstitch.MinimapCopyView;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "me.pajic.mapstitch.minimap.MinimapOverlay$MinimapView")
public abstract class MinimapViewMixin implements MinimapCopyView {
    @Unique
    private static final int DRAWN_CENTER_REACH_PIXELS = 156;

    @Unique
    private static final int PAST_EDGE_PIXELS = 64;

    @Shadow
    @Final
    private double centerX;

    @Shadow
    @Final
    private double centerZ;

    @Shadow
    @Final
    private int blocksPerPixel;

    @Unique
    private @Nullable WorldFold exotic_worlds$fold;

    @Unique
    private WorldCopies.@Nullable Copy exotic_worlds$copy;

    @Override
    public void exotic_worlds$setFold(@Nullable WorldFold fold) {
        this.exotic_worlds$fold = fold;
    }

    @Override
    public List<WorldCopies.Copy> exotic_worlds$getCopies() {
        int reach = (DRAWN_CENTER_REACH_PIXELS + PAST_EDGE_PIXELS) * this.blocksPerPixel;
        return WorldCopies.meeting(this.exotic_worlds$fold, Mth.floor(this.centerX) - reach,
                Mth.floor(this.centerZ) - reach, Mth.ceil(this.centerX) + reach, Mth.ceil(this.centerZ) + reach);
    }

    @Override
    public void exotic_worlds$lookAtCopy(WorldCopies.@Nullable Copy copy) {
        this.exotic_worlds$copy = copy;
    }

    @ModifyReturnValue(method = "centerX", at = @At("RETURN"))
    private double exotic_worlds$centerXFromCopy(double viewCenterX) {
        WorldCopies.Copy copy = this.exotic_worlds$copy;
        return copy == null ? viewCenterX : viewCenterX - copy.dx();
    }

    @ModifyReturnValue(method = "centerZ", at = @At("RETURN"))
    private double exotic_worlds$centerZFromCopy(double viewCenterZ) {
        WorldCopies.Copy copy = this.exotic_worlds$copy;
        return copy == null ? viewCenterZ : viewCenterZ - copy.dz();
    }

    @WrapMethod(method = "x")
    private float exotic_worlds$xOfCopy(double worldX, double worldZ, Operation<Float> original) {
        Vec3 seated = exotic_worlds$seat(worldX, worldZ);
        return original.call(seated.x, seated.z);
    }

    @WrapMethod(method = "z")
    private float exotic_worlds$zOfCopy(double worldX, double worldZ, Operation<Float> original) {
        Vec3 seated = exotic_worlds$seat(worldX, worldZ);
        return original.call(seated.x, seated.z);
    }

    @Unique
    private Vec3 exotic_worlds$seat(double worldX, double worldZ) {
        WorldCopies.Copy copy = this.exotic_worlds$copy;
        return copy != null
                ? new Vec3(worldX + copy.dx(), 0.0, worldZ + copy.dz())
                : NearestCopy.toward(this.exotic_worlds$fold, new Vec3(this.centerX, 0.0, this.centerZ),
                        new Vec3(worldX, 0.0, worldZ));
    }
}
