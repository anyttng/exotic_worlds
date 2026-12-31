package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.MainIslandHeight;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.OctaveField;
import com.exoticworlds.engine.noise.ShiftField;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.engine.noise.SmearedField;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public record CuboidNoise(CuboidFold fold) implements ShapeNoise {
    @Override
    public NoiseField compileNoise(Context context, NormalNoise noise) {
        return CuboidOctaves.compile(this.fold.getCuboidAtlas(), context.getHorizontalScale(),
                divisorsOfDefaultAxes(context), noise);
    }

    @Override
    public OctaveField compileOctaves(Context context, PerlinNoise noise) {
        return CuboidOctaves.compile(this.fold.getCuboidAtlas(), context.getHorizontalScale(),
                divisorsOfDefaultAxes(context), noise);
    }

    @Override
    public OctaveField compileLeaf(Context context, ImprovedNoise noise) {
        return CuboidOctaves.compile(this.fold.getCuboidAtlas(), context.getHorizontalScale(),
                divisorsOfDefaultAxes(context), noise);
    }

    @Override
    public SmearedField compileSmearedStack(Context context, PerlinNoise stack, int octaveCount,
            double xzMultiplier, double xzFactor) {
        return CuboidSmearedStack.compile(this.fold.getCuboidAtlas(), divisorsOfDefaultAxes(context), stack,
                octaveCount, xzMultiplier / xzFactor);
    }

    @Override
    public ShiftField compileTransposedShift(NormalNoise noise) {
        CuboidOctaves octaves = CuboidOctaves.compile(this.fold.getCuboidAtlas(), NoiseConstants.SHIFT_SCALE,
                BoxDivisors.UNDIVIDED, noise);
        return (context, blockX, blockZ) -> octaves.sampleSecond(blockX, 0.0, blockZ);
    }

    @Override
    public WarpField compileWarp(WarpSlot.Request request) {
        return CuboidWarpedNoise.compile(this.fold.getCuboidAtlas(), request);
    }

    @Override
    public SimplexField createSimplexField(double scale, SimplexNoise noise) {
        return CuboidSimplexStandIn.of(this.fold.getCuboidAtlas(), scale, noise);
    }

    @Override
    public EndIslandField createEndIslandField(SimplexNoise islandNoise) {
        CuboidEndIslands islands = CuboidEndIslands.of(this.fold.getCuboidAtlas());
        return (blockX, blockZ) -> islands.outerHeightValue(islandNoise, blockX, blockZ);
    }

    @Override
    public float getMainIslandHeight(int blockX, int blockZ) {
        BlockPos center = this.fold.nearestCopy(new BlockPos(blockX, 0, blockZ), BlockPos.ZERO);
        return MainIslandHeight.heightValue(blockX - center.getX(), blockZ - center.getZ());
    }

    private static BoxDivisors divisorsOfDefaultAxes(Context context) {
        if (context.getSlotAxes() != SlotAxes.DEFAULT) {
            throw new IllegalArgumentException("A cuboid samples noise on the default slot axes only, got "
                    + context.getSlotAxes());
        }

        return BoxDivisors.of(context.getDivisors());
    }
}
