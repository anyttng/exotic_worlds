package com.exoticworlds.compat.embersatlas;

public final class EmbersAtlasLineInjectionTargets {
    public static final String FAR_PING_SURFACE = "lambda$far$2";
    public static final String RENDER = "render";
    public static final String ADD_VERTEX = "Lcom/mojang/blaze3d/vertex/BufferBuilder;"
            + "addVertex(Lorg/joml/Matrix4f;FFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;";
    public static final String END_QUAD =
            "Lcom/mojang/blaze3d/vertex/BufferBuilder;buildOrThrow()Lcom/mojang/blaze3d/vertex/MeshData;";
    public static final int QUAD_SIZE_ORDINAL = 1;

    private EmbersAtlasLineInjectionTargets() {
    }
}
