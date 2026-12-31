package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.shape.cuboid.stretch.client.CuboidStretch;
import com.exoticworlds.shape.cuboid.stretch.client.CutSections;
import com.exoticworlds.shape.cuboid.stretch.client.EntityStatePlacer;
import com.exoticworlds.shape.cuboid.stretch.client.StretchPipelines;
import com.exoticworlds.shape.cuboid.stretch.client.StretchedFrustum;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    private @Nullable ClientLevel level;

    @Inject(method = "update", at = @At("HEAD"))
    private void exotic_worlds$beginStretch(Camera camera, CallbackInfo callback) {
        if (this.level != null) {
            CuboidStretch.beginFrame(this.level, camera.position());
        }
    }

    @ModifyExpressionValue(
            method = "cullTerrain",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;smartCull:Z"))
    private boolean exotic_worlds$keepSectionsBehindStretch(boolean isCulling) {
        return isCulling && !CuboidStretch.isActive();
    }

    @ModifyExpressionValue(
            method = "cullTerrain",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SectionOcclusionGraph;consumeFrustumUpdate()Z"))
    private boolean exotic_worlds$listSectionsOfMovedPicture(boolean isUpdateNeeded) {
        return CuboidStretch.tryTakePictureMove() || isUpdateNeeded;
    }

    @ModifyReturnValue(method = "offsetFrustum", at = @At("RETURN"))
    private static Frustum exotic_worlds$keepStretchedSections(Frustum original) {
        return StretchedFrustum.whileStretched(original);
    }

    @Inject(method = "prepareChunkRenders", at = @At("HEAD"))
    private void exotic_worlds$prepareStretch(CallbackInfoReturnable<ChunkSectionsToRender> callback) {
        StretchPipelines.prepare();
    }

    @ModifyExpressionValue(
            method = "prepareChunkRenders",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;"
                            + "getSectionMesh()Lnet/minecraft/client/renderer/chunk/SectionMesh;"))
    private SectionMesh exotic_worlds$drawCutChunkOnce(SectionMesh mesh,
            @Local SectionRenderDispatcher.RenderSection section) {
        return CutSections.drawnMesh(section, mesh);
    }

    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState exotic_worlds$placeInPicture(EntityRenderState state, Entity entity,
            float partialTicks) {
        EntityStatePlacer.place(state, entity, partialTicks);
        return state;
    }
}
