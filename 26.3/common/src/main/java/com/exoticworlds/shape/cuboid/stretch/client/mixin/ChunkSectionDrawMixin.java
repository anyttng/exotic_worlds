package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.shape.cuboid.stretch.client.StretchPipelines;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;

@Mixin({ChunkSectionsToRender.DrawIndirect.class, ChunkSectionsToRender.DrawSeparate.class})
public class ChunkSectionDrawMixin {
    @ModifyArg(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline("
                            + "Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)"
                            + "Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"))
    private RenderPipeline exotic_worlds$drawStretched(RenderPipeline pipeline) {
        return StretchPipelines.choose(pipeline);
    }
}
