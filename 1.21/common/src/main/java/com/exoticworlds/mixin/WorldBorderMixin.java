package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.fold.CuboidBorder;
import com.exoticworlds.engine.fold.LatticeBorder;
import com.exoticworlds.engine.fold.SeamBorder;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@Mixin(WorldBorder.class)
public class WorldBorderMixin implements FoldHolder {
    @Unique
    private WorldFold exotic_worlds$fold = WorldFolds.NOOP;

    @Unique
    private double @Nullable [] exotic_worlds$wallBounds;

    @Unique
    private @Nullable VoxelShape exotic_worlds$wall;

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
        if (!fold.isWrapped()) {
            return original.call();
        }

        double minX = getMinX();
        double maxX = getMaxX();
        double minZ = getMinZ();
        double maxZ = getMaxZ();
        if (fold.getCuboidAtlas() != null) {
            return new CuboidBorder(fold, minX, maxX, minZ, maxZ).wallAround((minX + maxX) / 2.0, (minZ + maxZ) / 2.0);
        }

        double[] bounds = this.exotic_worlds$wallBounds;
        VoxelShape wall = this.exotic_worlds$wall;
        if (wall == null || bounds == null
                || bounds[0] != minX || bounds[1] != maxX || bounds[2] != minZ || bounds[3] != maxZ) {
            wall = exotic_worlds$buildWall(new LatticeBorder(fold.getBlockLattice(), minX, maxX, minZ, maxZ));
            this.exotic_worlds$wall = wall;
            this.exotic_worlds$wallBounds = new double[] {minX, maxX, minZ, maxZ};
        }

        return wall;
    }

    @Unique
    private static boolean exotic_worlds$isForeign(WorldFold fold, double x, double z) {
        return fold.isForeignBlock(Direction.Axis.X, x) || fold.isForeignBlock(Direction.Axis.Z, z);
    }

    @Unique
    private SeamBorder exotic_worlds$border(WorldFold fold) {
        return SeamBorder.of(fold, getMinX(), getMaxX(), getMinZ(), getMaxZ());
    }

    @Unique
    private static VoxelShape exotic_worlds$buildWall(LatticeBorder border) {
        VoxelShape wall = Shapes.INFINITY;
        for (Vec3 shift : border.getWallShifts()) {
            wall = Shapes.join(wall, Shapes.box(
                    Math.floor(border.minX() + shift.x), Double.NEGATIVE_INFINITY, Math.floor(border.minZ() + shift.z),
                    Math.ceil(border.maxX() + shift.x), Double.POSITIVE_INFINITY, Math.ceil(border.maxZ() + shift.z)),
                    BooleanOp.ONLY_FIRST);
        }

        return wall;
    }
}
