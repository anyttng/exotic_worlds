package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;

public final class StretchPipelines {
    private static final BindGroupLayout LAYOUT =
            BindGroupLayout.builder().withUniform(StretchBlock.NAME, UniformType.UNIFORM_BUFFER).build();
    private static final StretchedCopies<RenderPipeline> COPIES = new StretchedCopies<>(StretchPipelines::copyOf);

    public static void prepare() {
        StretchValues values = CuboidStretch.prepareDraw(() -> !COPIES.hasFailed());
        if (values != null) {
            StretchUniform.write(values);
        }
    }

    public static RenderPipeline choose(RenderPipeline pipeline, RenderPassLayout.Subpass subpass) {
        return COPIES.choose(pipeline, copy -> RenderSystem.getCompiledPipelineNullable(copy, subpass) != null);
    }

    private static Optional<RenderPipeline> copyOf(RenderPipeline pipeline) {
        if (!StretchBlock.GAME_VERTEX_SHADER.equals(pipeline.getShaders().get(ShaderType.VERTEX))) {
            return Optional.empty();
        }

        List<@Nullable ColorTargetState> targets = pipeline.getColorTargetStates();
        RenderPipeline.Snippet game = new RenderPipeline.Snippet(
                pipeline.getShaders(),
                Optional.of(pipeline.getShaderDefines()),
                Optional.of(pipeline.getBindGroupLayouts()),
                targets.toArray(ColorTargetState[]::new),
                targets.size(),
                Optional.ofNullable(pipeline.getDepthStencilState()),
                Optional.of(pipeline.getPolygonMode()),
                Optional.of(pipeline.isCull()),
                pipeline.getVertexFormatBindings().toArray(VertexFormat[]::new),
                Optional.of(pipeline.getPrimitiveTopology()),
                pipeline.pushConstantSize());
        return Optional.of(RenderPipeline.builder(game)
                .withLocation(StretchBlock.locationOf(pipeline.getLocation()))
                .withVertexShader(StretchBlock.VERTEX_SHADER)
                .withBindGroupLayout(LAYOUT)
                .build());
    }

    private StretchPipelines() {
    }
}
