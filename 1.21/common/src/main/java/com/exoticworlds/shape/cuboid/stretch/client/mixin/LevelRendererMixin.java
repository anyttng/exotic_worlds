package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.shape.cuboid.stretch.client.CuboidStretch;
import com.exoticworlds.shape.cuboid.stretch.client.StretchShaders;
import com.exoticworlds.shape.cuboid.stretch.client.StretchedFrustum;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    private @Nullable ClientLevel level;

    @Inject(method = "setupRender", at = @At("HEAD"))
    private void exotic_worlds$beginStretch(Camera camera, Frustum frustum, boolean isFrustumCaptured,
            boolean isSpectator, CallbackInfo callback) {
        if (this.level != null) {
            CuboidStretch.beginFrame(this.level, camera.getPosition());
            StretchShaders.prepare();
        }
    }

    @ModifyExpressionValue(
            method = "setupRender",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;smartCull:Z"))
    private boolean exotic_worlds$keepSectionsBehindStretch(boolean isCulling) {
        return isCulling && !CuboidStretch.isActive();
    }

    @ModifyExpressionValue(
            method = "setupRender",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;consumeFrustumUpdate()Z"))
    private boolean exotic_worlds$listSectionsOfMovedPicture(boolean isUpdateNeeded) {
        return CuboidStretch.tryTakePictureMove() || isUpdateNeeded;
    }

    @ModifyReturnValue(method = "offsetFrustum", at = @At("RETURN"))
    private static Frustum exotic_worlds$keepStretchedSections(Frustum original) {
        return StretchedFrustum.whileStretched(original);
    }

    @ModifyExpressionValue(
            method = "renderSectionLayer",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;getShader()"
                            + "Lnet/minecraft/client/renderer/ShaderInstance;"))
    private @Nullable ShaderInstance exotic_worlds$drawStretched(@Nullable ShaderInstance shader) {
        return StretchShaders.choose(shader);
    }

    @ModifyExpressionValue(
            method = "renderSectionLayer",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$CompiledSection;"
                            + "isEmpty(Lnet/minecraft/client/renderer/RenderType;)Z"))
    private boolean exotic_worlds$drawCutChunkOnce(boolean isEmpty,
            @Local SectionRenderDispatcher.RenderSection section) {
        BlockPos origin = section.getOrigin();
        return isEmpty || CuboidStretch.isDrawnElsewhere(
                SectionPos.blockToSectionCoord(origin.getX()), SectionPos.blockToSectionCoord(origin.getZ()));
    }
}
