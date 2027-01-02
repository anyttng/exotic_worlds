package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.eminus.mesh.client.MeshWiring;
import com.eminus.mesh.model.MeshModels;
import com.eminus.session.DimensionRuntime;
import com.exoticworlds.compat.eminus.CellFoldHolder;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(MeshWiring.class)
public class MeshWiringMixin {
    @ModifyReturnValue(method = "models", at = @At("RETURN"))
    private static MeshModels exotic_worlds$offsetUnderTheSessionsFold(MeshModels models,
            @Local(argsOnly = true) DimensionRuntime runtime) {
        CellFoldHolder.setFold(models, CellFoldHolder.getFold(runtime));
        return models;
    }
}
