package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.accessors.LightStepFrame;
import com.exoticworlds.engine.fold.LightStep;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;

@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineOcclusionMixin {
    @ModifyArg(
            method = "propagateIncrease",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/lighting/BlockLightEngine;shapeOccludes"
                            + "(JLnet/minecraft/world/level/block/state/BlockState;"
                            + "JLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z"),
            index = 3)
    private BlockState exotic_worlds$readTargetInSourceFrame(BlockState toState) {
        return LightStep.inSourceFrame(((LightStepFrame) (Object) this).exotic_worlds$getStepOrientation(), toState);
    }
}
