package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.BorderWallOrienter;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.core.ForeignFrames;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.fold.SeamBorder;
import com.exoticworlds.engine.fold.SeamBorderCache;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

@Mixin(WorldBorder.class)
public class WorldBorderMixin implements FoldHolder, BorderWallOrienter {
    @Unique
    private WorldFold exotic_worlds$fold = WorldFolds.NOOP;

    @Unique
    private final SeamBorderCache exotic_worlds$borders = new SeamBorderCache();

    @Shadow
    public double getMinX() {
        throw new AssertionError();
    }

    @Shadow
    public double getMaxX() {
        throw new AssertionError();
    }

    @Shadow
    public double getMinZ() {
        throw new AssertionError();
    }

    @Shadow
    public double getMaxZ() {
        throw new AssertionError();
    }

    @Override
    public WorldFold exotic_worlds$getFold() {
        return this.exotic_worlds$fold;
    }

    @Override
    public void exotic_worlds$setFold(WorldFold fold) {
        this.exotic_worlds$fold = fold;
    }

    @ModifyReturnValue(method = "isWithinBounds(DDD)Z", at = @At("RETURN"))
    private boolean exotic_worlds$boundsThroughSeam(boolean original, double x, double z, double marginBlocks) {
        WorldFold fold = this.exotic_worlds$fold;
        return fold.isWrapped() && !exotic_worlds$isForeign(fold, x, z)
                ? exotic_worlds$border(fold).isInside(x, z, marginBlocks)
                : original;
    }

    @ModifyReturnValue(method = "getDistanceToBorder(DD)D", at = @At("RETURN"))
    private double exotic_worlds$distanceThroughSeam(double original, double x, double z) {
        WorldFold fold = this.exotic_worlds$fold;
        return fold.isWrapped() && !exotic_worlds$isForeign(fold, x, z)
                ? exotic_worlds$border(fold).distanceToEdgeBlocks(x, z)
                : original;
    }

    @ModifyReturnValue(method = "clampToBounds(DDD)Lnet/minecraft/core/BlockPos;", at = @At("RETURN"))
    private BlockPos exotic_worlds$clampThroughSeam(BlockPos original, double x, double y, double z) {
        WorldFold fold = this.exotic_worlds$fold;
        return fold.isWrapped() && !exotic_worlds$isForeign(fold, x, z)
                ? BlockPos.containing(fold.fold(exotic_worlds$border(fold).clamped(x, y, z)))
                : original;
    }

    @WrapMethod(method = "getCollisionShape")
    private VoxelShape exotic_worlds$wallThroughSeam(Operation<VoxelShape> original) {
        WorldFold fold = this.exotic_worlds$fold;
        return fold.isWrapped() ? exotic_worlds$border(fold).getWall() : original.call();
    }

    @Override
    public VoxelShape exotic_worlds$orientWall(VoxelShape wall, double x, double z) {
        WorldFold fold = this.exotic_worlds$fold;
        return fold.isWrapped() ? exotic_worlds$border(fold).orientWall(wall, x, z) : wall;
    }

    @Unique
    private static boolean exotic_worlds$isForeign(WorldFold fold, double x, double z) {
        return ForeignFrames.isForeignBlock(fold, Direction.Axis.X, x)
                || ForeignFrames.isForeignBlock(fold, Direction.Axis.Z, z);
    }

    @Unique
    private SeamBorder exotic_worlds$border(WorldFold fold) {
        return this.exotic_worlds$borders.get(fold, getMinX(), getMaxX(), getMinZ(), getMaxZ());
    }
}
