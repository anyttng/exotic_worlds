package com.exoticworlds.core.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;

class NeighborReachTest {
    private static final int SECTION_Y = 0;
    private static final int SWEEP_CHUNKS = 40;

    private record Case(ShapeModel shape, boolean isTwice) {
    }

    private static final List<Case> CASES = List.of(
            new Case(FlatShape.rectangle(), false),
            new Case(ShapeFixtures.torus(WorldLoopBounds.ofWidth(14)), false),
            new Case(ShapeFixtures.torus(WorldLoopBounds.ofWidth(3)), false),
            new Case(ShapeFixtures.torus(WorldLoopBounds.ofWidth(2)), true),
            new Case(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 3)), false),
            new Case(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.Z, 2)), true),
            new Case(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(0, 14, 0, 2), 5), false),
            new Case(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(0, 14, 0, 2), 2), true),
            new Case(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(0, 14, 0, 1), 6), true),
            new Case(new CuboidShape(16, 16, 16), true));

    private static boolean isAnyNeighborReachedTwice(WorldFold fold) {
        for (int x = -SWEEP_CHUNKS; x <= SWEEP_CHUNKS; x++) {
            for (int z = -SWEEP_CHUNKS; z <= SWEEP_CHUNKS; z++) {
                long node = SectionPos.asLong(x, SECTION_Y, z);
                if (fold.foldSectionNode(node) == node && isReachedTwiceFrom(fold, node)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isReachedTwiceFrom(WorldFold fold, long node) {
        Set<Long> reached = new HashSet<>();
        for (int stepX = -1; stepX <= 1; stepX++) {
            for (int stepZ = -1; stepZ <= 1; stepZ++) {
                if (!reached.add(fold.foldSectionNodeFrom(node, SectionPos.offset(node, stepX, 0, stepZ)))) {
                    return true;
                }
            }
        }

        return false;
    }

    @Test
    void aFoldSaysWhetherTwoStepsFromOneChunkMeet() {
        for (Case tested : CASES) {
            WorldFold fold = WorldFolds.of(tested.shape());

            assertEquals(tested.isTwice(), isAnyNeighborReachedTwice(fold), "steps of " + tested.shape());
            assertEquals(tested.isTwice(), fold.isReachingNeighborTwice(), "answer of " + tested.shape());
        }
    }
}
