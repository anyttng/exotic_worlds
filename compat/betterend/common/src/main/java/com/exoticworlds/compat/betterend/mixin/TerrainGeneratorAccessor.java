package com.exoticworlds.compat.betterend.mixin;

import java.util.concurrent.locks.ReentrantLock;

import org.betterx.betterend.world.generator.IslandLayer;
import org.betterx.betterend.world.generator.TerrainGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TerrainGenerator.class)
public interface TerrainGeneratorAccessor {
    @Accessor("LOCKER")
    static ReentrantLock exotic_worlds$getLocker() {
        throw new AssertionError();
    }

    @Accessor("largeIslands")
    static IslandLayer exotic_worlds$getLargeIslands() {
        throw new AssertionError();
    }

    @Accessor("mediumIslands")
    static IslandLayer exotic_worlds$getMediumIslands() {
        throw new AssertionError();
    }

    @Accessor("smallIslands")
    static IslandLayer exotic_worlds$getSmallIslands() {
        throw new AssertionError();
    }
}
