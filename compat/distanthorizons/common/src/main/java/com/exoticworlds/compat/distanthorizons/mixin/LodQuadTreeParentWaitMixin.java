package com.exoticworlds.compat.distanthorizons.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.distanthorizons.DhKeys;
import com.exoticworlds.compat.distanthorizons.DhShapes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seibel.distanthorizons.core.level.IDhClientLevel;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPos2D;
import com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree;
import com.seibel.distanthorizons.core.render.QuadTree.LodRenderSection;
import com.seibel.distanthorizons.core.util.objects.quadTree.QuadTree;

@Mixin(LodQuadTree.class)
public class LodQuadTreeParentWaitMixin {
    @Shadow
    @Final
    private IDhClientLevel level;

    @WrapOperation(
            method = "recursivelyUpdateRenderSectionNode",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/seibel/distanthorizons/core/render/QuadTree/LodRenderSection;canRender()Z"))
    private boolean exotic_worlds$waitOnlyForADrawnParent(LodRenderSection parent, Operation<Boolean> original) {
        boolean canRender = original.call(parent);
        DhBlockPos2D center = ((QuadTree<?>) (Object) this).getCenterBlockPos();
        return canRender || !DhKeys.isSectionDrawn(DhShapes.of(this.level), center.x, center.z, parent.pos);
    }
}
