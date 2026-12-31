package com.exoticworlds.accessors;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

@Timeout(60)
class InvalidStructureStartTest {
    private static final int WIDTH_CHUNKS = 32;

    private static final ChunkPos CENTER = new ChunkPos(0, 0);

    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS)));

    @Test
    void anInvalidStartComesBackUntouched() {
        StructureStart start = new StructureStart(null, CENTER, 0, new PiecesContainer(List.of()));
        WorldGenLevel unusedLevel = null;

        StructureStart framed = ((FramedStructureStart) (Object) start)
                .exotic_worlds$framedToward(unusedLevel, TORUS, CENTER);

        assertSame(start, framed, "an invalid start was not handed straight back");
    }
}
