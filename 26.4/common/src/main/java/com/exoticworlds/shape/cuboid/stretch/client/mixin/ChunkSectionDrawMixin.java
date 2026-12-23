package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.shape.cuboid.stretch.client.StretchPipelines;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;

import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

@Mixin({ChunkSectionsToRender.DrawIndirect.class, ChunkSectionsToRender.DrawSeparate.class})
public class ChunkSectionDrawMixin {
    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline("
                            + "Lcom/mojang/blaze3d/pipeline/RenderPipeline;"
                            + "Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;)"
                            + "Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"),
            index = 0)
    private RenderPipeline exotic_worlds$drawStretched(RenderPipeline pipeline, RenderPassLayout.Subpass subpass) {
        return StretchPipelines.choose(pipeline, subpass);
    }
}
