package com.exoticworlds.compat.embersatlas;

public final class EmbersAtlasLineInjectionTargets {
    public static final String FAR_PING_SURFACE = "lambda$far$0";
    public static final String RENDER = "extractRenderState";
    public static final String ADD_VERTEX = "Lcom/mojang/blaze3d/vertex/BufferBuilder;"
            + "addVertex(Lorg/joml/Matrix4fc;FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;";
    public static final String END_QUAD =
            "Ldev/tysontheember/embersatlas/client/Draw;end(Lcom/mojang/blaze3d/vertex/BufferBuilder;)V";
    public static final int QUAD_SIZE_ORDINAL = 0;

    private EmbersAtlasLineInjectionTargets() {
    }
}
