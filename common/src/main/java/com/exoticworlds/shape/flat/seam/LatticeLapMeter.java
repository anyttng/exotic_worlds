package com.exoticworlds.shape.flat.seam;

import java.util.List;

import com.exoticworlds.engine.mechanics.LapGain;
import com.exoticworlds.engine.mechanics.LapMeter;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public record LatticeLapMeter(PeriodicFold fold) implements LapMeter {
    @Override
    public List<LapGain> measure(Vec3 from, Vec3 step) {
        TranslationLattice lattice = this.fold.getBlockLattice();
        double alongX = lattice.isSkewed()
                ? step.x - step.z * lattice.getSkew() / lattice.getZ().domainLength
                : step.x;
        return List.of(gainOn(lattice, Direction.Axis.X, alongX), gainOn(lattice, Direction.Axis.Z, step.z));
    }

    private static LapGain gainOn(TranslationLattice lattice, Direction.Axis axis, double blocks) {
        WrapDomain domain = lattice.getAxis(axis);
        return domain.isLooped()
                ? LapGain.of(axis.getName(), domain.domainLength, blocks)
                : LapGain.atZero(axis.getName());
    }
}
