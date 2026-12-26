package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

public final class StretchPipelines {
    private static final BindGroupLayout LAYOUT =
            BindGroupLayout.builder().withUniform(StretchBlock.NAME, UniformType.UNIFORM_BUFFER).build();
    private static final StretchedCopies<RenderPipeline> COPIES = new StretchedCopies<>(StretchPipelines::copyOf);

    public static void prepare() {
        StretchValues values = CuboidStretch.prepareDraw(StretchPipelines::isReady);
        if (values != null) {
            StretchUniform.write(values);
        }
    }

    private static boolean isReady() {
        for (ChunkSectionLayer layer : ChunkSectionLayer.values()) {
            if (COPIES.copyOf(layer.pipeline(), StretchPipelines::isCompiled) == null) {
                return false;
            }
        }

        return true;
    }

    public static RenderPipeline choose(RenderPipeline pipeline) {
        return COPIES.choose(pipeline, StretchPipelines::isCompiled);
    }

    private static boolean isCompiled(RenderPipeline copy) {
        return RenderSystem.getDevice().precompilePipeline(copy).isValid();
    }

    private static Optional<RenderPipeline> copyOf(RenderPipeline pipeline) {
        if (!StretchBlock.GAME_VERTEX_SHADER.equals(pipeline.getVertexShader())) {
            return Optional.empty();
        }

        @Nullable ColorTargetState[] targets = pipeline.getColorTargetStates();
        RenderPipeline.Snippet game = new RenderPipeline.Snippet(
                Optional.of(pipeline.getVertexShader()),
                Optional.of(pipeline.getFragmentShader()),
                Optional.of(pipeline.getShaderDefines()),
                Optional.of(pipeline.getBindGroupLayouts()),
                targets,
                targets.length,
                Optional.ofNullable(pipeline.getDepthStencilState()),
                Optional.of(pipeline.getPolygonMode()),
                Optional.of(pipeline.isCull()),
                pipeline.getVertexFormatBindings(),
                Optional.of(pipeline.getPrimitiveTopology()));
        return Optional.of(RenderPipeline.builder(game)
                .withLocation(StretchBlock.locationOf(pipeline.getLocation()))
                .withVertexShader(StretchBlock.VERTEX_SHADER)
                .withBindGroupLayout(LAYOUT)
                .build());
    }

    private StretchPipelines() {
    }
}
