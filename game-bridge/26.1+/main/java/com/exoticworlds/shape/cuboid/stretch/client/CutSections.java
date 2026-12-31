package com.exoticworlds.shape.cuboid.stretch.client;

import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;

public final class CutSections {
    public static SectionMesh drawnMesh(SectionRenderDispatcher.RenderSection section, SectionMesh mesh) {
        long node = section.getSectionNode();
        return CuboidStretch.isDrawnElsewhere(SectionPos.x(node), SectionPos.z(node)) ? CompiledSectionMesh.EMPTY : mesh;
    }

    private CutSections() {
    }
}
