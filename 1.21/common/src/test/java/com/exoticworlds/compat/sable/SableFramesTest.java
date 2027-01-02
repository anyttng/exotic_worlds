package com.exoticworlds.compat.sable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.ForeignSpan;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.ForeignFrameLoopFold;
import com.exoticworlds.shape.flat.fold.WorldLoopFold;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;

import net.minecraft.world.level.ChunkPos;

class SableFramesTest {
    private static final int PLOTS_PER_SIDE = 1 << SubLevelContainer.DEFAULT_LOG_SIZE_LENGTH;
    private static final int WORLD_WIDTH_CHUNKS = 101;
    private static final int LOG_PLOT_SIZE = SubLevelContainer.DEFAULT_LOG_PLOT_SIZE;

    @Test
    void sablesDefaultPlotGridIsTheChunkSpanTheFrameReports() {
        ForeignSpan span = SableFrames.plotChunks(SubLevelContainer.DEFAULT_ORIGIN, PLOTS_PER_SIDE, LOG_PLOT_SIZE);

        assertEquals(1_280_000, span.min(), "plot origin 10000 at 128 chunks per plot");
        assertEquals(1_296_384, span.max(), "128 plots of 128 chunks past that origin");
    }

    @Test
    void aPlotChunkStaysInPlaceUnderTheFoldReadBeforeTheLevel() {
        CarriedShape carried = new CarriedShape(null, ShapeFixtures.torus(WorldLoopBounds.ofWidth(WORLD_WIDTH_CHUNKS)),
                ShapeOptions.DEFAULT);
        ChunkPos plotChunk = new ChunkPos(1_280_064, 1_280_064);

        assertNotEquals(plotChunk, carried.getFold().fold(plotChunk));
        assertSame(plotChunk, new ForeignFrameLoopFold((WorldLoopFold) carried.getFold(),
                List.of(new SableFrames().getFrameBeforeLevel().orElseThrow()))
                .fold(plotChunk));
    }

    @Test
    void theSideLengthIsTheWholeSpanRegardlessOfWhereTheOriginSits() {
        int side = PLOTS_PER_SIDE << LOG_PLOT_SIZE;

        assertEquals(side, SableFrames.plotChunks(0, PLOTS_PER_SIDE, LOG_PLOT_SIZE).max());
        assertEquals(-128, SableFrames.plotChunks(-1, PLOTS_PER_SIDE, LOG_PLOT_SIZE).min(),
                "the shift is applied to the plot index, not to the count of chunks in a plot");
        assertEquals(side - 128, SableFrames.plotChunks(-1, PLOTS_PER_SIDE, LOG_PLOT_SIZE).max());
    }
}
