package com.exoticworlds.compat.ultraterraforged.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.exoticworlds.compat.worldgen.terraforged.ContinentWarp;
import com.exoticworlds.compat.worldgen.terraforged.RiverReach;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.compat.ultraterraforged.UltraTerraForgedRiverReach;

import net.minecraft.core.Direction;
import com.pandaismyname1.ultraterraforged.concurrent.Resource;
import com.pandaismyname1.ultraterraforged.data.preset.settings.WorldSettings;
import com.pandaismyname1.ultraterraforged.world.worldgen.cell.Cell;
import com.pandaismyname1.ultraterraforged.world.worldgen.continent.SimpleContinent;
import com.pandaismyname1.ultraterraforged.world.worldgen.continent.simple.ContinentGenerator;
import com.pandaismyname1.ultraterraforged.world.worldgen.noise.domain.Domain;
import com.pandaismyname1.ultraterraforged.world.worldgen.noise.NoiseUtil;
import com.pandaismyname1.ultraterraforged.world.worldgen.util.PosUtil;

@Mixin(value = ContinentGenerator.class, remap = false)
public abstract class ContinentGeneratorMixin {
    @Unique
    private static final String FREQUENCY =
            "Lcom/pandaismyname1/ultraterraforged/world/worldgen/continent/simple/ContinentGenerator;frequency:F";

    @Unique
    private static final String CENTER_QUOTIENT = "? / this.frequency";

    @Unique
    private static final String EXPRESSION = "MIXINEXTRAS:EXPRESSION";

    @Unique
    private static final String WINNER_X = "continentWinnerX";

    @Unique
    private static final String WINNER_Z = "continentWinnerZ";

    @Unique
    private static final String X_QUOTIENT = "continentXQuotient";

    @Unique
    private static final String Z_QUOTIENT = "continentZQuotient";

    @Unique
    private static final int X_READ = 0;

    @Unique
    private static final int Z_READ = 1;

    @Unique
    private static final int X_DIVISOR_READ = 2;

    @Unique
    private static final int Z_DIVISOR_READ = 3;

    @Unique
    private static final int X_DIVISION = 0;

    @Unique
    private static final int Z_DIVISION = 1;

    @Shadow
    protected float frequency;

    @Shadow
    private WorldSettings.ControlPoints controlPoints;

    @WrapMethod(method = "apply")
    private void exotic_worlds$closeApply(Cell cell, float x, float y, Operation<Void> original,
            @Share(WINNER_X) LocalIntRef winnerX, @Share(WINNER_Z) LocalIntRef winnerZ,
            @Share(X_QUOTIENT) LocalFloatRef xQuotient, @Share(Z_QUOTIENT) LocalFloatRef zQuotient) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            original.call(cell, x, y);
            return;
        }

        try (RtfLap.Frame.Scope lattice = frame.octave(this.frequency)) {
            float getXScale = frame.getXScale();
            float getZScale = frame.getZScale();
            float latticeX = frame.latticeX(x, y);
            float latticeZ = frame.shiftZ(y);
            original.call(cell, latticeX, latticeZ);
            int cellX = winnerX.get();
            int cellZ = winnerZ.get();
            int canonicalX = frame.foldX(cellX, cellZ);
            int canonicalZ = frame.foldZ(cellZ);
            if (canonicalX != cellX || canonicalZ != cellZ) {
                try (Resource<Cell> resource = Cell.getResource()) {
                    Cell canonical = resource.get();
                    original.call(canonical, latticeX + (canonicalX - cellX) / getXScale,
                            latticeZ + (canonicalZ - cellZ) / getZScale);
                    cell.continentX = canonical.continentX;
                    cell.continentZ = canonical.continentZ;
                }
            }

            if (frame.isSheared()) {
                cell.continentX = (int) frame.outerX(xQuotient.get(), zQuotient.get());
            }
        }
    }

    @WrapMethod(method = "getEdgeValue")
    private float exotic_worlds$closeEdge(float x, float y, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(x, y);
        }

        try (RtfLap.Frame.Scope lattice = frame.octave(this.frequency)) {
            return original.call(frame.latticeX(x, y), frame.shiftZ(y));
        }
    }

    @WrapMethod(method = "getNearestCenter")
    private long exotic_worlds$closeCenter(float x, float z, Operation<Long> original,
            @Share(WINNER_X) LocalIntRef winnerX, @Share(WINNER_Z) LocalIntRef winnerZ,
            @Share(X_QUOTIENT) LocalFloatRef xQuotient, @Share(Z_QUOTIENT) LocalFloatRef zQuotient) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(x, z);
        }

        try (RtfLap.Frame.Scope lattice = frame.octave(this.frequency)) {
            float getXScale = frame.getXScale();
            float getZScale = frame.getZScale();
            float latticeX = frame.latticeX(x, z);
            float latticeZ = frame.shiftZ(z);
            long center = original.call(latticeX, latticeZ);
            int cellX = winnerX.get();
            int cellZ = winnerZ.get();
            int canonicalX = frame.foldX(cellX, cellZ);
            int canonicalZ = frame.foldZ(cellZ);
            if (canonicalX != cellX || canonicalZ != cellZ) {
                center = original.call(latticeX + (canonicalX - cellX) / getXScale,
                        latticeZ + (canonicalZ - cellZ) / getZScale);
            }

            return frame.isSheared()
                    ? PosUtil.pack((int) frame.outerX(xQuotient.get(), zQuotient.get()), PosUtil.unpackRight(center))
                    : center;
        }
    }

    @WrapMethod(method = "getDistanceToOcean")
    private float exotic_worlds$firstCoast(int x, int z, float dx, float dz, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        float reach = frame == null ? RiverReach.UNBOUNDED : UltraTerraForgedRiverReach.INSTANCE.reach(frame);
        if (reach == RiverReach.UNBOUNDED) {
            return original.call(x, z, dx, dz);
        }

        return RiverReach.distanceToOcean(((SimpleContinent) (Object) this)::getEdgeValue,
                this.controlPoints.shallowOcean, x, z, dx, dz, reach);
    }

    @WrapOperation(method = {"apply", "getEdgeValue", "getNearestCenter"}, at = @At(value = "INVOKE",
            target = "Lcom/pandaismyname1/ultraterraforged/world/worldgen/noise/domain/Domain;getOffsetX(FFI)F"))
    private float exotic_worlds$warpX(Domain warp, float x, float z, int seed, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(warp, x, z, seed);
        }

        float xRatio = ContinentWarp.ratio(frame, Direction.Axis.X, this.frequency);
        float zRatio = ContinentWarp.ratio(frame, Direction.Axis.Z, this.frequency);
        try (RtfLap.Frame.Scope warped = ContinentWarp.enter(frame, xRatio, zRatio)) {
            return original.call(warp, x / xRatio, z / zRatio, seed) * xRatio;
        }
    }

    @WrapOperation(method = {"apply", "getEdgeValue", "getNearestCenter"}, at = @At(value = "INVOKE",
            target = "Lcom/pandaismyname1/ultraterraforged/world/worldgen/noise/domain/Domain;getOffsetZ(FFI)F"))
    private float exotic_worlds$warpZ(Domain warp, float x, float z, int seed, Operation<Float> original) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        if (frame == null) {
            return original.call(warp, x, z, seed);
        }

        float xRatio = ContinentWarp.ratio(frame, Direction.Axis.X, this.frequency);
        float zRatio = ContinentWarp.ratio(frame, Direction.Axis.Z, this.frequency);
        try (RtfLap.Frame.Scope warped = ContinentWarp.enter(frame, xRatio, zRatio)) {
            return original.call(warp, x / xRatio, z / zRatio, seed) * zRatio;
        }
    }

    @ModifyExpressionValue(method = {"apply", "getEdgeValue", "getNearestCenter"},
            at = @At(value = "FIELD", target = FREQUENCY, opcode = Opcodes.GETFIELD, ordinal = X_READ))
    private float exotic_worlds$snapX(float frequency) {
        return RtfLap.snapped(Direction.Axis.X, frequency);
    }

    @ModifyExpressionValue(method = {"apply", "getEdgeValue", "getNearestCenter"},
            at = @At(value = "FIELD", target = FREQUENCY, opcode = Opcodes.GETFIELD, ordinal = Z_READ))
    private float exotic_worlds$snapZ(float frequency) {
        return RtfLap.snapped(Direction.Axis.Z, frequency);
    }

    @ModifyExpressionValue(method = {"apply", "getNearestCenter"},
            at = @At(value = "FIELD", target = FREQUENCY, opcode = Opcodes.GETFIELD, ordinal = X_DIVISOR_READ))
    private float exotic_worlds$snapDivisorX(float frequency) {
        return RtfLap.snapped(Direction.Axis.X, frequency);
    }

    @ModifyExpressionValue(method = {"apply", "getNearestCenter"},
            at = @At(value = "FIELD", target = FREQUENCY, opcode = Opcodes.GETFIELD, ordinal = Z_DIVISOR_READ))
    private float exotic_worlds$snapDivisorZ(float frequency) {
        return RtfLap.snapped(Direction.Axis.Z, frequency);
    }

    @Definition(id = "frequency", field = FREQUENCY)
    @Expression(CENTER_QUOTIENT)
    @ModifyExpressionValue(method = "apply", at = @At(value = EXPRESSION, ordinal = X_DIVISION))
    private float exotic_worlds$keepAppliedX(float quotient, @Local(name = "cellX") int cellX,
            @Local(name = "cellY") int cellY, @Share(WINNER_X) LocalIntRef winnerX,
            @Share(WINNER_Z) LocalIntRef winnerZ, @Share(X_QUOTIENT) LocalFloatRef xQuotient) {
        winnerX.set(cellX);
        winnerZ.set(cellY);
        xQuotient.set(quotient);
        return quotient;
    }

    // The winning cell's jittered point lies inside the cell, so flooring it gives the cell back.
    @Definition(id = "frequency", field = FREQUENCY)
    @Expression(CENTER_QUOTIENT)
    @ModifyExpressionValue(method = "getNearestCenter", at = @At(value = EXPRESSION, ordinal = X_DIVISION))
    private float exotic_worlds$keepNearestX(float quotient, @Local(name = "centerX") float centerX,
            @Local(name = "centerY") float centerY, @Share(WINNER_X) LocalIntRef winnerX,
            @Share(WINNER_Z) LocalIntRef winnerZ, @Share(X_QUOTIENT) LocalFloatRef xQuotient) {
        winnerX.set(NoiseUtil.floor(centerX));
        winnerZ.set(NoiseUtil.floor(centerY));
        xQuotient.set(quotient);
        return quotient;
    }

    @Definition(id = "frequency", field = FREQUENCY)
    @Expression(CENTER_QUOTIENT)
    @ModifyExpressionValue(method = {"apply", "getNearestCenter"}, at = @At(value = EXPRESSION, ordinal = Z_DIVISION))
    private float exotic_worlds$keepZ(float quotient, @Share(Z_QUOTIENT) LocalFloatRef zQuotient) {
        zQuotient.set(quotient);
        return quotient;
    }
}
