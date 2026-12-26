package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.shape.cuboid.stretch.client.CutSections;
import com.exoticworlds.shape.cuboid.stretch.client.StretchPipelines;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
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
}
