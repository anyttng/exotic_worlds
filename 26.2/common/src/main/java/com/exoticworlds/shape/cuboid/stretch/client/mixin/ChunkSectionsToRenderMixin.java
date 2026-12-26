package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.shape.cuboid.stretch.client.StretchPipelines;
import com.exoticworlds.shape.cuboid.stretch.client.StretchUniform;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;

import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

@Mixin(ChunkSectionsToRender.class)
public class ChunkSectionsToRenderMixin {
    @Inject(
            method = "renderGroup",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;"
                            + "bindDefaultUniforms(Lcom/mojang/blaze3d/systems/RenderPass;)V",
                    shift = At.Shift.AFTER))
    private void exotic_worlds$bindStretch(CallbackInfo callback, @Local RenderPass renderPass) {
        StretchUniform.bind(renderPass);
    }

    @ModifyArg(
            method = "renderGroup",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderPass;"
                            + "setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private RenderPipeline exotic_worlds$drawStretched(RenderPipeline pipeline) {
        return StretchPipelines.choose(pipeline);
    }
}
