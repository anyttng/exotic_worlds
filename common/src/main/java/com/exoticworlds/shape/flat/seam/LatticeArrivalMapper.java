package com.exoticworlds.shape.flat.seam;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ArrivalMapper;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.phys.Vec3;

public record LatticeArrivalMapper(PeriodicFold fold) implements ArrivalMapper {
    @Override
    public Vec3 map(WorldFold source, Vec3 position, double declaredScale) {
        TranslationLattice from = PeriodicFold.require(source).getBlockLattice();
        TranslationLattice to = this.fold.getBlockLattice();
        Vec3 mapped = this.fold.fold(new Vec3(
                position.x * to.getX().scaleFrom(from.getX(), declaredScale),
                position.y,
                position.z * to.getZ().scaleFrom(from.getZ(), declaredScale)));
        return mapped.x == position.x && mapped.z == position.z ? position : mapped;
    }
}
