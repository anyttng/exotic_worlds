package com.exoticworlds.compat.arsnouveau.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.accessors.NavigationShifter;
import com.exoticworlds.accessors.NavigationStateShifter;
import com.exoticworlds.accessors.PathCarry;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.seam.NavigationCarry;
import com.exoticworlds.engine.seam.SeamSteering;
import com.hollingsworth.arsnouveau.common.entity.pathfinding.AbstractAdvancedPathNavigate;
import com.hollingsworth.arsnouveau.common.entity.pathfinding.IStuckHandler;
import com.hollingsworth.arsnouveau.common.entity.pathfinding.MinecoloniesAdvancedPathNavigate;
import com.hollingsworth.arsnouveau.common.entity.pathfinding.PathResult;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

@Mixin(value = MinecoloniesAdvancedPathNavigate.class, remap = false)
public abstract class AdvancedPathNavigateMixin extends AbstractAdvancedPathNavigate implements NavigationStateShifter {
    @Shadow
    private PathResult<?> pathResult;

    @Shadow
    private @Nullable BlockPos desiredPos;

    @Shadow
    private IStuckHandler stuckHandler;

    @Unique
    private DeckTransformation exotic_worlds$pendingLap = DeckTransformation.IDENTITY;

    protected AdvancedPathNavigateMixin(Mob entity, Level level) {
        super(entity, level);
    }

    @WrapMethod(method = "moveToXYZ")
    private PathResult<?> exotic_worlds$targetThroughSeam(double x, double y, double z, double speedFactor,
            Operation<PathResult<?>> original) {
        BlockPos target = BlockPos.containing(x, y, z);
        BlockPos seated = SeamSteering.nearestCopy(this.ourEntity, target);
        return original.call(x + (seated.getX() - target.getX()), y, z + (seated.getZ() - target.getZ()),
                speedFactor);
    }

    @Inject(method = "setPathJob", at = @At("HEAD"))
    private void exotic_worlds$clearPendingShift(CallbackInfoReturnable<PathResult<?>> cir) {
        this.exotic_worlds$pendingLap = DeckTransformation.IDENTITY;
    }

    @ModifyExpressionValue(method = "processCompletedCalculationResult", at = @At(value = "INVOKE",
            target = "Lcom/hollingsworth/arsnouveau/common/entity/pathfinding/PathResult;getPath()Lnet/minecraft/world/level/pathfinder/Path;"))
    private @Nullable Path exotic_worlds$adoptInCurrentFrame(@Nullable Path computed) {
        if (computed != null && !this.exotic_worlds$pendingLap.isIdentity()) {
            ((PathCarry) (Object) computed).exotic_worlds$carry(this.exotic_worlds$pendingLap,
                    NavigationCarry.footprintOf(this.ourEntity));
        }

        this.exotic_worlds$pendingLap = DeckTransformation.IDENTITY;
        return computed;
    }

    @Override
    public void exotic_worlds$carryOwnState(DeckTransformation lap) {
        this.destination = exotic_worlds$carried(this.destination, lap);
        this.originalDestination = exotic_worlds$carried(this.originalDestination, lap);
        this.desiredPos = exotic_worlds$carried(this.desiredPos, lap);
        if (this.pathResult != null && this.pathResult.isComputing()) {
            this.exotic_worlds$pendingLap = new DeckTransformation(
                    this.exotic_worlds$pendingLap.blockTransform().then(lap.blockTransform()));
        }

        if (this.stuckHandler instanceof NavigationShifter handler) {
            handler.exotic_worlds$carry(lap);
        }
    }

    @Unique
    private static @Nullable BlockPos exotic_worlds$carried(@Nullable BlockPos pos, DeckTransformation lap) {
        return pos == null ? null : lap.apply(pos);
    }
}
