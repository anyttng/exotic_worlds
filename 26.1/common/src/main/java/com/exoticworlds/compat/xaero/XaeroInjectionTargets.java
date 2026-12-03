package com.exoticworlds.compat.xaero;

public final class XaeroInjectionTargets {
    public static final String MAP_PROCESSOR_GET_LEAF_MAP_REGION =
            "Lxaero/map/MapProcessor;getLeafMapRegion(IIIZ)Lxaero/map/region/MapRegion;";
    public static final String GUI_MAP_RENDER_TEXTURED_MODAL_RECT_WITH_LIGHTING_3 =
            "Lxaero/map/gui/GuiMap;renderTexturedModalRectWithLighting3(Lorg/joml/Matrix4f;FFFF"
                    + "Lcom/mojang/blaze3d/textures/GpuTextureView;Z"
                    + "Lxaero/map/graphics/renderer/multitexture/MultiTextureRenderTypeRenderer;)V";
    public static final String GUI_MAP_RENDER_TEXTURED_MODAL_SUB_RECT_WITH_LIGHTING =
            "Lxaero/map/gui/GuiMap;renderTexturedModalSubRectWithLighting(Lorg/joml/Matrix4f;FFFFFFFF"
                    + "Lcom/mojang/blaze3d/textures/GpuTextureView;Z"
                    + "Lxaero/map/graphics/renderer/multitexture/MultiTextureRenderTypeRenderer;)V";
    public static final String MINIMAP_ELEMENT_RENDERER_HANDLER_TRANSFORM_AND_RENDER_FOR_RENDERER =
            "transformAndRenderForRenderer(Ljava/lang/Object;Lxaero/hud/minimap/element/render/MinimapElementRenderer;Ljava/lang/Object;ID"
                    + "Lxaero/hud/minimap/element/render/MinimapElementRenderInfo;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)Z";
    public static final String MINIMAP_ELEMENT_RENDERER_HANDLER_TRANSFORM_AND_RENDER_FOR_RENDERER_AT_POSITION =
            "Lxaero/hud/minimap/element/render/MinimapElementRendererHandler;transformAndRenderForRenderer(Ljava/lang/Object;DDD"
                    + "Lxaero/hud/minimap/element/render/MinimapElementRenderer;Ljava/lang/Object;ID"
                    + "Lxaero/hud/minimap/element/render/MinimapElementRenderInfo;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)Z";

    private XaeroInjectionTargets() {
    }
}
