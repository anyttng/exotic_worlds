package com.exoticworlds.compat.betterend;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.worldgen.LapFrame;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

public final class EndTerrainLap {
    private static volatile @Nullable EndTerrainLap current;

    private final PeriodicFold fold;

    private final TranslationLattice lattice;

    private final LapFrame frame;

    EndTerrainLap(PeriodicFold fold) {
        this.fold = fold;
        this.lattice = fold.getBlockLattice();
        this.frame = new LapFrame(this.lattice);
    }

    public static void capture(ServerLevel level) {
        current = of(GeneratorShapes.getWrappedFold(level.getChunkSource().getGenerator()));
    }

    static @Nullable EndTerrainLap of(@Nullable WorldFold fold) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? null : new EndTerrainLap(periodic);
    }

    public static @Nullable EndTerrainLap getCurrent() {
        return current;
    }

    public WorldFold getFold() {
        return this.fold;
    }

    public int foldX(int blockX, int blockZ) {
        return this.lattice.foldX(blockX, blockZ);
    }

    public int foldZ(int blockZ) {
        return this.lattice.foldZ(blockZ);
    }

    public double frameX(double x, double z) {
        return this.frame.frameX(x, z);
    }

    public boolean isSheared() {
        return this.frame.getShear() != 0.0;
    }

    public double period(Direction.Axis axis, double unitBlocks) {
        WrapDomain domain = this.lattice.getAxis(axis);
        return domain.isLooped() ? domain.domainLength / unitBlocks : OpenSimplexStandIn.UNBOUNDED;
    }

    public IslandLapGrid grid(double distance) {
        return new IslandLapGrid(IslandLapAxis.of(this.lattice.getX(), distance),
                IslandLapAxis.of(this.lattice.getZ(), distance), this.frame);
    }
}
