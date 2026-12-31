package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.shape.cuboid.stretch.client.EntityFrustum;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @ModifyVariable(method = "shouldRender", at = @At("HEAD"), argsOnly = true)
    private Frustum exotic_worlds$cullByDrawnPlace(Frustum frustum) {
        return EntityFrustum.whileStretched(frustum);
    }
}
