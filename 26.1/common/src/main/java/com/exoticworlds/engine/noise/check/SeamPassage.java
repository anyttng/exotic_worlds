package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidEdge;
import com.exoticworlds.engine.noise.GenerationFoldContext;

import net.minecraft.world.level.levelgen.DensityFunction;

sealed interface SeamPassage permits SeamCauseSearch.Lap, EdgePassage {
    static List<SeamPassage> of(WorldFold fold) {
        CuboidAtlas atlas = fold.getCuboidAtlas();
        return atlas != null
                ? List.copyOf(EdgePassage.of(fold, atlas))
                : List.copyOf(SeamCauseSearch.Lap.of(fold.getBlockLattice()));
    }

    List<SeamCauseSearch.Point> samples();

    SeamCauseSearch.Point away(SeamCauseSearch.Point point);

    <T> T reading(SeamCauseSearch.Point at, Supplier<T> read);

    @Nullable CuboidEdge edge();

    default boolean isDifferentAt(DensityFunction node, WorldFold fold, SeamCauseSearch.Point point) {
        double here = computed(node, fold, point);
        double there = computed(node, fold, away(point));
        return Double.doubleToLongBits(here) != Double.doubleToLongBits(there);
    }

    private double computed(DensityFunction node, WorldFold fold, SeamCauseSearch.Point at) {
        DensityFunction.FunctionContext context = new DensityFunction.SinglePointContext(at.x(), at.y(), at.z());
        return GenerationFoldContext.withFold(fold, () -> reading(at, () -> node.compute(context)));
    }
}
