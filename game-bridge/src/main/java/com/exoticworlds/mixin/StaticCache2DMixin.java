package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.StepWindow;

import net.minecraft.util.StaticCache2D;

@Mixin(StaticCache2D.class)
public abstract class StaticCache2DMixin implements StepWindow {
    @Shadow
    @Final
    private int minX;

    @Shadow
    @Final
    private int minZ;

    @Shadow
    @Final
    private int sizeX;

    @Shadow
    @Final
    private int sizeZ;

    @Unique
    private boolean exotic_worlds$boundByLayer;

    @Unique
    private int exotic_worlds$layerRadius;

    @Shadow
    public abstract boolean contains(int x, int z);

    @Override
    public void exotic_worlds$boundByLayer() {
        this.exotic_worlds$boundByLayer = true;
    }

    @Override
    public void exotic_worlds$setLayerRadius(int radiusChunks) {
        this.exotic_worlds$layerRadius = radiusChunks;
    }

    @Override
    public boolean exotic_worlds$isStepAllowed(int chunkX, int chunkZ) {
        if (!this.exotic_worlds$boundByLayer) {
            return this.contains(chunkX, chunkZ);
        }

        return Math.abs(chunkX - this.minX - this.sizeX / 2) <= this.exotic_worlds$layerRadius
                && Math.abs(chunkZ - this.minZ - this.sizeZ / 2) <= this.exotic_worlds$layerRadius;
    }
}
