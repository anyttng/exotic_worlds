package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.accessors.FoldedRandomState;
import com.exoticworlds.engine.gen.BaseHeights;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

@Mixin(ChunkGenerator.class)
public class ChunkGeneratorBaseHeightMixin {
    @WrapMethod(method = "getFirstFreeHeight")
    private int exotic_worlds$readFoldedBaseHeight(int x, int z, Heightmap.Types type,
            LevelHeightAccessor heightAccessor, RandomState randomState, Operation<Integer> original) {
        BaseHeights heights = ((FoldedRandomState) (Object) randomState).exotic_worlds$getBaseHeights();
        if (heights == null || !((Object) this instanceof NoiseBasedChunkGenerator)) {
            return original.call(x, z, type, heightAccessor, randomState);
        }

        return heights.heightAt(x, z, type, () -> original.call(x, z, type, heightAccessor, randomState));
    }
}
