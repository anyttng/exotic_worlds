package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.accessors.RegionReachSource;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;

@Mixin(WorldGenRegion.class)
public class WorldGenRegionWriteZoneMixin {
    @WrapMethod(method = "isWithinWriteZone(II)Z")
    private boolean exotic_worlds$writeZoneThroughTheSeam(int chunkX, int chunkZ, Operation<Boolean> original) {
        ChunkPos named = ((RegionReachSource) this).exotic_worlds$getRestatedName(chunkX, chunkZ);
        return named == null
                ? original.call(chunkX, chunkZ)
                : original.call(named.x(), named.z());
    }
}
