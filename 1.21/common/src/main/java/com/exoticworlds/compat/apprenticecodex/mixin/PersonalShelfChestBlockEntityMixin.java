package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.personalshelf.PersonalShelfChestBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PersonalShelfChestBlockEntity.class, remap = false)
public abstract class PersonalShelfChestBlockEntityMixin {
    @ModifyExpressionValue(method = "serverTick",
            at = @At(value = "INVOKE", target = InjectionTargets.PLAYER_POSITION))
    private static Vec3 exotic_worlds$ownerBesideShelf(Vec3 owner, @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockPos pos) {
        return SeamRange.toward(level, Vec3.atCenterOf(pos), owner);
    }
}
