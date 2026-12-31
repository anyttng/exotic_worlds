package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.shape.cuboid.stretch.client.CuboidStretch;
import com.exoticworlds.shape.cuboid.stretch.client.EntityStatePlacer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Shadow
    private @Nullable ClientLevel level;

    @Shadow
    @Final
    private LevelRenderState levelRenderState;

    @Inject(method = "extract", at = @At("HEAD"))
    private void exotic_worlds$beginStretch(DeltaTracker deltaTracker, Camera camera, float worldPartialTicks,
            CallbackInfo callback) {
        if (this.level == null) {
            return;
        }

        CuboidStretch.beginFrame(this.level, camera.position());
        if (CuboidStretch.isActive()) {
            this.levelRenderState.cameraRenderState.smartCull = false;
        }
    }

    @ModifyExpressionValue(
            method = "extract",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;consumeFrustumUpdate()Z"))
    private boolean exotic_worlds$listSectionsOfMovedPicture(boolean isUpdateNeeded) {
        return CuboidStretch.tryTakePictureMove() || isUpdateNeeded;
    }

    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState exotic_worlds$placeInPicture(EntityRenderState state, Entity entity,
            float partialTicks) {
        EntityStatePlacer.place(state, entity, partialTicks);
        return state;
    }
}
