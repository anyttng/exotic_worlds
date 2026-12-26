package com.exoticworlds.compat.scalablelux.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.compat.scalablelux.LightLockFolds;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.level.BoundLevelFold;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.lighting.LevelLightEngine;

@Mixin(targets = "ca.spottedleaf.starlight.common.light.StarLightInterface", remap = false)
public class StarLightInterfaceMixin implements FoldSource {
    @Shadow
    @Final
    protected @Nullable Level world;

    @Shadow
    @Final
    protected boolean isClientSide;

    @Shadow
    @Final
    public LevelLightEngine lightEngine;

    @Shadow
    @Final
    private int instanceId;

    @Unique
    private final BoundLevelFold exotic_worlds$bound = new BoundLevelFold();

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$registerLockOwner(CallbackInfo ci) {
        this.exotic_worlds$bound.bind(this.world);
        if (!this.isClientSide) {
            LightLockFolds.register(this.instanceId, this.lightEngine, this);
        }
    }

    @Override
    public @Nullable WorldFold exotic_worlds$getWrappedFold() {
        return this.exotic_worlds$bound.getWrapped();
    }
}
