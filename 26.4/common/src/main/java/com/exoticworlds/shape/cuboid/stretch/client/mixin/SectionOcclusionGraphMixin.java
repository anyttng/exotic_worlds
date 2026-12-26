package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.WholeViewFrustum;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.culling.Frustum;

@Mixin(SectionOcclusionGraph.class)
public class SectionOcclusionGraphMixin {
    @ModifyReturnValue(method = "offsetFrustum", at = @At("RETURN"))
    private static Frustum exotic_worlds$keepStretchedSections(Frustum original) {
        return WholeViewFrustum.whileStretched(original);
    }
}
