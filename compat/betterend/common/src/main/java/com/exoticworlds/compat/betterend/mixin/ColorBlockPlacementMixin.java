package com.exoticworlds.compat.betterend.mixin;

import org.betterx.betterend.blocks.HelixTreeLeavesBlock;
import org.betterx.betterend.blocks.JellyshroomCapBlock;
import org.betterx.betterend.blocks.UmbrellaTreeMembraneBlock;
import org.betterx.betterend.noise.OpenSimplexNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.worldgen.LapNoise;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

import net.minecraft.world.item.context.BlockPlaceContext;

@Mixin({HelixTreeLeavesBlock.class, JellyshroomCapBlock.class, UmbrellaTreeMembraneBlock.class})
public class ColorBlockPlacementMixin {
    @Unique
    private static final String GET_STATE_FOR_PLACEMENT =
            "getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;)"
            + "Lnet/minecraft/world/level/block/state/BlockState;";

    @Unique
    private static final String SCALED = "? * @(?)";

    @Unique
    private static final int X_PRODUCT = 0;

    @Unique
    private static final int Z_PRODUCT = 2;

    @Expression(SCALED)
    @ModifyExpressionValue(method = GET_STATE_FOR_PLACEMENT,
            at = @At(value = BetterEndInjectionTargets.EXPRESSION, ordinal = X_PRODUCT))
    private double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Expression(SCALED)
    @ModifyExpressionValue(method = GET_STATE_FOR_PLACEMENT,
            at = @At(value = BetterEndInjectionTargets.EXPRESSION, ordinal = Z_PRODUCT))
    private double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    // The client predicts the placement too, so it reads the same lap noise through its own fold.
    @WrapOperation(method = GET_STATE_FOR_PLACEMENT,
            at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_3D))
    private double exotic_worlds$lapColorNoise(OpenSimplexNoise noise, double x, double y, double z,
            Operation<Double> original, @Local(argsOnly = true) BlockPlaceContext context,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        WorldFold fold = WorldLoopAttachments.getFoldOfReader(context.getLevel());
        return fold.isWrapped()
                ? LapNoise.eval(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), fold, x, y, z,
                        xScale.get(), zScale.get())
                : original.call(noise, x, y, z);
    }
}
