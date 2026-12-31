package com.exoticworlds.shape.flat.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;

class LapPassagesTest {
    private static final int WIDTH_CHUNKS = 32;
    private static final int WIDTH_BLOCKS = 512;
    private static final int SKEW_CHUNKS = 5;
    private static final int SKEW_BLOCKS = 80;
    private static final LapPassage LAP = new LapPassage(Direction.Axis.X, WIDTH_BLOCKS, 0);
    private static final LapPassage Z_LAP = new LapPassage(Direction.Axis.Z, 0, WIDTH_BLOCKS);
    private static final LapPassage SKEWED_Z_LAP = new LapPassage(Direction.Axis.Z, SKEW_BLOCKS, WIDTH_BLOCKS);

    @Test
    void aTorusHasALapOnEachAxis() {
        LapPassages passages = passagesOf(ShapeFixtures.torus(WIDTH_CHUNKS));

        assertEquals(List.of(LAP, Z_LAP), passages.laps());
        assertEquals("axis=X,Z width_blocks=512,512", passages.describe());
        assertEquals(passages.describe(), passages.describeBroken(List.of(LAP)));
    }

    @Test
    void aCylinderHasItsOneLap() {
        LapPassages passages = passagesOf(ShapeFixtures.cylinder(Direction.Axis.X, WIDTH_CHUNKS));

        assertEquals(List.of(LAP), passages.laps());
        assertEquals("axis=X width_blocks=512", passages.describe());
    }

    @Test
    void theZLapOfASkewedTorusMovesXByTheSkew() {
        assertEquals(List.of(LAP, SKEWED_Z_LAP),
                passagesOf(ShapeFixtures.latticeTorus(WIDTH_CHUNKS, WIDTH_CHUNKS, SKEW_CHUNKS)).laps());
    }

    @Test
    void theQuartAcrossALapHoldsTheBlockAcrossIt() {
        for (SeamPassage passage : List.of(LAP, Z_LAP, SKEWED_Z_LAP)) {
            for (SeamPoint sample : passage.samples()) {
                assertEquals(quartOf(passage.away(sample)), passage.awayQuart(quartOf(sample)));
            }
        }
    }

    @Test
    void aBreakIsToldByItsDimensionAndField() {
        assertEquals(Component.translatable("commands.exotic_worlds.check_edge.broken", "minecraft:overworld",
                "erosion"), LAP.describeBreak("minecraft:overworld", "erosion"));
    }

    private static LapPassages passagesOf(FlatShape shape) {
        return LapPassages.of(PeriodicFolds.of(shape).getBlockLattice());
    }

    private static SeamPoint quartOf(SeamPoint block) {
        return new SeamPoint(QuartPos.fromBlock(block.x()), QuartPos.fromBlock(block.y()),
                QuartPos.fromBlock(block.z()));
    }
}
