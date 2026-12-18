package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.BlockOffsetSeed;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = InjectionTargets.DRIP_PARTICLE_BLOCK)
public class DripParticleOffsetMixin {
    @WrapOperation(
            method = InjectionTargets.DRIP_PARTICLE_SPAWN,
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_STATE_GET_OFFSET))
    private static Vec3 exotic_worlds$seedDripOffset(BlockState state, BlockPos pos, Operation<Vec3> original,
            @Local(argsOnly = true) Level level) {
        BlockOffsetSeed scope = BlockOffsetSeed.enter(level, state);
        try {
            return original.call(state, pos);
        } finally {
            BlockOffsetSeed.exit(scope);
        }
    }
}
