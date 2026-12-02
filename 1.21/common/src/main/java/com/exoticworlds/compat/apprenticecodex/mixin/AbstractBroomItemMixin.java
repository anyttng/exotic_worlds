package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.item.broom.AbstractBroomItem;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = AbstractBroomItem.class, remap = false)
public abstract class AbstractBroomItemMixin {
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target = InjectionTargets.AABB_CONTAINS))
    private boolean exotic_worlds$obstructionBesideEye(AABB obstruction, Vec3 eye, Operation<Boolean> original,
            @Local(argsOnly = true) Player player) {
        return original.call(FoldedBoxQuery.toward(player, eye, obstruction), eye);
    }
}
