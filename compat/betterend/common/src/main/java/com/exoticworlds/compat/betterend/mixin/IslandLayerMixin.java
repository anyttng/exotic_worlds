package com.exoticworlds.compat.betterend.mixin;

import java.util.List;

import org.betterx.bclib.sdf.SDF;
import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.generator.IslandLayer;
import org.betterx.betterend.world.generator.LayerOptions;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.compat.betterend.EndTerrainLap;
import com.exoticworlds.compat.betterend.IslandLapGrid;
import com.exoticworlds.compat.betterend.IslandLayerState;
import com.exoticworlds.compat.betterend.IslandLayerStateHolder;
import com.exoticworlds.compat.betterend.SeatedIslandPos;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

import net.minecraft.core.BlockPos;

@Mixin(IslandLayer.class)
public abstract class IslandLayerMixin implements IslandLayerStateHolder {
    @Unique
    private static final String UPDATE_POSITIONS = "updatePositions";

    @Unique
    private static final String CALCULATE_SDF = "calculateSDF";

    @Unique
    private static final String DISTANCE = "Lorg/betterx/betterend/world/generator/LayerOptions;distance:F";

    @Unique
    private static final String GET_SEED = "Lorg/betterx/betterend/world/generator/IslandLayer;getSeed(II)I";

    @Unique
    private static final String GET_ISLAND =
            "Lorg/betterx/betterend/world/generator/IslandLayer;getIsland(Lnet/minecraft/core/BlockPos;)"
            + "Lorg/betterx/bclib/sdf/SDF;";

    @Unique
    private static final String BLOCK_POS = "net/minecraft/core/BlockPos";

    @Unique
    private static final String MATH_ABS = "Ljava/lang/Math;abs(I)I";

    @Unique
    private static final int CELL_X_DISTANCE = 0;

    @Unique
    private static final int CELL_Z_DISTANCE = 1;

    @Unique
    private static final int JITTER_X_DISTANCE = 2;

    @Unique
    private static final int JITTER_Z_DISTANCE = 3;

    @Unique
    private static final int LOOP_START = 0;

    @Unique
    private static final int ISLAND = 0;

    @Unique
    private static final int CENTRAL_ISLAND = 1;

    @Shadow
    @Final
    private List<BlockPos> positions;

    @Shadow
    private int lastX;

    @Shadow
    private int lastZ;

    @Shadow
    @Final
    private LayerOptions options;

    @Unique
    private @Nullable EndTerrainLap exotic_worlds$lap;

    @Unique
    private @Nullable IslandLapGrid exotic_worlds$grid;

    @Unique
    private int exotic_worlds$lastHeight;

    @Override
    public IslandLayerState exotic_worlds$saveState() {
        return new IslandLayerState(List.copyOf(this.positions), this.lastX, this.lastZ, this.exotic_worlds$lastHeight);
    }

    @Override
    public void exotic_worlds$restoreState(IslandLayerState state) {
        this.positions.clear();
        this.positions.addAll(state.positions());
        this.lastX = state.lastX();
        this.lastZ = state.lastZ();
        this.exotic_worlds$lastHeight = state.lastHeight();
    }

    @WrapMethod(method = UPDATE_POSITIONS)
    private void exotic_worlds$updatePositionsOnLap(double x, double z, int maxHeight, Operation<Void> original) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        if (lap != this.exotic_worlds$lap) {
            this.exotic_worlds$lap = lap;
            this.exotic_worlds$grid = lap == null ? null : lap.grid(this.options.distance);
            this.lastX = Integer.MIN_VALUE;
        }

        IslandLapGrid grid = this.exotic_worlds$grid;
        if (grid == null) {
            original.call(x, z, maxHeight);
            return;
        }

        if (maxHeight != this.exotic_worlds$lastHeight) {
            this.exotic_worlds$lastHeight = maxHeight;
            this.lastX = Integer.MIN_VALUE;
        }

        original.call(grid.frameX(x, z), z, maxHeight);
    }

    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = {
            @At(value = "FIELD", target = DISTANCE, ordinal = CELL_X_DISTANCE),
            @At(value = "FIELD", target = DISTANCE, ordinal = JITTER_X_DISTANCE)})
    private float exotic_worlds$lapCellX(float distance) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? distance : (float) grid.x().cellBlocks();
    }

    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = {
            @At(value = "FIELD", target = DISTANCE, ordinal = CELL_Z_DISTANCE),
            @At(value = "FIELD", target = DISTANCE, ordinal = JITTER_Z_DISTANCE)})
    private float exotic_worlds$lapCellZ(float distance) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? distance : (float) grid.z().cellBlocks();
    }

    @Definition(id = "pox", local = @Local(type = int.class, name = "pox"))
    @Expression("pox = @(?)")
    @ModifyExpressionValue(method = UPDATE_POSITIONS,
            at = @At(value = BetterEndInjectionTargets.EXPRESSION, ordinal = LOOP_START))
    private int exotic_worlds$firstCellX(int first) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? first : Math.min(first, -grid.getReachCellsX());
    }

    @Definition(id = "pox", local = @Local(type = int.class, name = "pox"))
    @Expression("pox < @(?)")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private int exotic_worlds$pastLastCellX(int pastLast) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? pastLast : Math.max(pastLast, grid.getReachCellsX() + 1);
    }

    @Definition(id = "px", local = @Local(type = int.class, name = "px"))
    @Definition(id = "pz", local = @Local(type = int.class, name = "pz"))
    @Expression("@((long) px * (long) px + (long) pz * (long) pz) > ?")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private long exotic_worlds$squaredCellsFromOrigin(long squared, @Local(name = "px") int cellX,
            @Local(name = "pz") int cellZ) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? squared : grid.squaredCellsFromOrigin(cellX, cellZ);
    }

    @WrapOperation(method = UPDATE_POSITIONS, at = @At(value = "INVOKE", target = GET_SEED))
    private int exotic_worlds$canonicalSeed(IslandLayer layer, int cellX, int cellZ, Operation<Integer> original) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null
                ? original.call(layer, cellX, cellZ)
                : original.call(layer, grid.x().wrap(cellX), grid.z().wrap(cellZ));
    }

    @Definition(id = "px", local = @Local(type = int.class, name = "px"))
    @Expression("(float) @(px) + ?")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private int exotic_worlds$canonicalJitterCellX(int cellX) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? cellX : grid.x().wrap(cellX);
    }

    @Definition(id = "pz", local = @Local(type = int.class, name = "pz"))
    @Expression("(float) @(pz) + ?")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private int exotic_worlds$canonicalJitterCellZ(int cellZ) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? cellZ : grid.z().wrap(cellZ);
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.X_SCALE_2D)
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.Z_SCALE_2D)
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(method = UPDATE_POSITIONS,
            at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private double exotic_worlds$coverageInBlocks(OpenSimplexNoise noise, double x, double z, Operation<Double> original,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        if (grid == null || !grid.isSheared()) {
            return original.call(noise, x, z);
        }

        return original.call(noise, grid.blockX(x / xScale.get(), z / zScale.get()) * xScale.get(), z);
    }

    @WrapOperation(method = UPDATE_POSITIONS, at = @At(value = "NEW", target = BLOCK_POS, ordinal = ISLAND))
    private BlockPos exotic_worlds$seatIsland(int x, int y, int z, Operation<BlockPos> original,
            @Local(name = "px") int cellX, @Local(name = "pz") int cellZ, @Local(name = "posX") double frameX,
            @Local(name = "posZ") double blockZ) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        if (grid == null) {
            return original.call(x, y, z);
        }

        return grid.seat(original.call((int) grid.blockX(frameX, blockZ), y, z), cellX, cellZ);
    }

    @WrapOperation(method = UPDATE_POSITIONS, at = @At(value = "NEW", target = BLOCK_POS, ordinal = CENTRAL_ISLAND))
    private BlockPos exotic_worlds$seatCentralIsland(int x, int y, int z, Operation<BlockPos> original,
            @Local(name = "ix") int cellX, @Local(name = "iz") int cellZ) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        BlockPos canonical = original.call(x, y, z);
        return grid == null ? canonical : grid.seatNearOrigin(canonical, cellX, cellZ);
    }

    @Definition(id = "abs", method = MATH_ABS)
    @Definition(id = "ix", local = @Local(type = int.class, name = "ix"))
    @Expression("abs(@(ix))")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private int exotic_worlds$centerCellsX(int cellX, @Local(name = "iz") int cellZ) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? cellX : Math.toIntExact(grid.cellsFromOrigin(cellX, cellZ)[0]);
    }

    @Definition(id = "abs", method = MATH_ABS)
    @Definition(id = "iz", local = @Local(type = int.class, name = "iz"))
    @Expression("abs(@(iz))")
    @ModifyExpressionValue(method = UPDATE_POSITIONS, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private int exotic_worlds$centerCellsZ(int cellZ, @Local(name = "ix") int cellX) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid == null ? cellZ : Math.toIntExact(grid.cellsFromOrigin(cellX, cellZ)[1]);
    }

    @ModifyVariable(method = UPDATE_POSITIONS, at = @At("STORE"), ordinal = 0)
    private long exotic_worlds$squaredFromNearestOrigin(long squared, @Local(name = "pos") BlockPos pos) {
        IslandLapGrid grid = this.exotic_worlds$grid;
        return grid != null && pos instanceof SeatedIslandPos seated
                ? grid.squaredFromNearestOrigin(seated.getCanonical())
                : squared;
    }

    @WrapOperation(method = CALCULATE_SDF, at = @At(value = "INVOKE", target = GET_ISLAND))
    private SDF exotic_worlds$canonicalIsland(IslandLayer layer, BlockPos pos, Operation<SDF> original) {
        return original.call(layer, pos instanceof SeatedIslandPos seated ? seated.getCanonical() : pos);
    }
}
