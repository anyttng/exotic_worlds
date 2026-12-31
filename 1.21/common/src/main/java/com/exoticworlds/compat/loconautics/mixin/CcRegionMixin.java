package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "com.lycoris.loconautics.compat.computercraft.CcNetwork$Region", remap = false)
public abstract class CcRegionMixin {
    @Shadow
    @Final
    private double minX;

    @Shadow
    @Final
    private double minY;

    @Shadow
    @Final
    private double minZ;

    @Shadow
    @Final
    private double maxX;

    @Shadow
    @Final
    private double maxY;

    @Shadow
    @Final
    private double maxZ;

    @WrapMethod(method = "contains")
    private boolean exotic_worlds$containsNearestCopy(String dimension, Vec3 point, Operation<Boolean> original) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension));
        Vec3 center = new Vec3(exotic_worlds$middle(this.minX, this.maxX, point.x),
                exotic_worlds$middle(this.minY, this.maxY, point.y),
                exotic_worlds$middle(this.minZ, this.maxZ, point.z));
        return original.call(dimension, point)
                || original.call(dimension, CreateSeamFold.nearestCopy(key, center, point));
    }

    @Unique
    private static double exotic_worlds$middle(double min, double max, double unbounded) {
        return Double.isInfinite(min) || Double.isInfinite(max) ? unbounded : (min + max) / 2.0;
    }
}
