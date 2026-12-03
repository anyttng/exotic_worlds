package com.exoticworlds.compat.xaero.mixin.map;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.xaero.XaeroExportAssembly;
import com.exoticworlds.compat.xaero.XaeroExportAssemblyHolder;
import com.exoticworlds.compat.xaero.XaeroInjectionTargets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import xaero.map.file.export.PNGExporter;
import xaero.map.graphics.renderer.multitexture.MultiTextureRenderTypeRenderer;
import xaero.map.gui.GuiMap;

@Mixin(value = PNGExporter.class, remap = false)
public abstract class PNGExporterTileCopiesMixin {
    @WrapOperation(
            method = "export",
            at = @At(value = "INVOKE", target = XaeroInjectionTargets.GUI_MAP_RENDER_TEXTURED_MODAL_RECT_WITH_LIGHTING_3))
    private void exotic_worlds$drawTileCopies(Matrix4f matrix, float x, float y, float widthPixels, float heightPixels,
            GpuTextureView texture, boolean hasLight, MultiTextureRenderTypeRenderer renderer, Operation<Void> original) {
        XaeroExportAssembly assembly = ((XaeroExportAssemblyHolder) this).exotic_worlds$getExportAssembly();
        if (assembly.isWalking()) {
            assembly.drawPlacements(x, y, (copyX, copyY, placement) -> GuiMap.renderTexturedModalSubRectWithLighting(
                    matrix, copyX, copyY, placement.u1(), placement.v1(), placement.u2(), placement.v2(),
                    placement.widthBlocks(), placement.heightBlocks(), texture, hasLight, renderer));
        } else {
            original.call(matrix, x, y, widthPixels, heightPixels, texture, hasLight, renderer);
        }
    }
}
