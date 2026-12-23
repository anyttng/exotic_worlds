package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.vertex.VertexFormat;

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
            for (boolean isMultiDraw : new boolean[] {false, true}) {
                if (COPIES.copyOf(layer.pipeline(isMultiDraw), StretchPipelines::isCompiled) == null) {
                    return false;
                }
            }
        }

        return true;
    }

    public static RenderPipeline choose(RenderPipeline pipeline) {
        return COPIES.choose(pipeline, StretchPipelines::isCompiled);
    }

    private static boolean isCompiled(RenderPipeline copy) {
        return RenderSystem.getCompiledPipelineNullable(copy) != null;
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
