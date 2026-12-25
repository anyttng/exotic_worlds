package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.content.conductor.ConductorEntity;
import com.railwayteam.railways.content.conductor.vent.VentBlock;

import net.minecraft.core.BlockPos;

@Mixin(VentBlock.class)
public class VentBlockMixin {
    @ModifyExpressionValue(method = "teleportConductorInternal",
            at = @At(value = "INVOKE",
                    target = "Lcom/railwayteam/railways/content/conductor/ConductorEntity;"
                            + "blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos exotic_worlds$conductorBesideVent(BlockPos conductorBlock, @Local(argsOnly = true) BlockPos vent,
            @Local(argsOnly = true) ConductorEntity conductor) {
        return SeamRange.toward(conductor, vent, conductorBlock);
    }
}
