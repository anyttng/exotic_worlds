package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.level.PublishedShapes;

import net.minecraft.world.level.Level;

class MapSeamFoldTest {
    private static final WorldFold PUBLISHED = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(64)));

    @AfterEach
    void forget() {
        PublishedShapes.clear();
    }

    @Test
    void withNoLevelAndNoServerTheMapTakesItsDimensionsPublishedFold() {
        PublishedShapes.publish(Level.OVERWORLD, PUBLISHED);

        assertSame(PUBLISHED, MapSeamFold.getWrappedFold(null, Level.OVERWORLD));
    }

    @Test
    void withNothingPublishedTheMapIsUnfolded() {
        assertNull(MapSeamFold.getWrappedFold(null, Level.OVERWORLD));
    }

    @Test
    void anotherDimensionsPublishedFoldIsNotTheMapsFold() {
        PublishedShapes.publish(Level.NETHER, PUBLISHED);

        assertNull(MapSeamFold.getWrappedFold(null, Level.OVERWORLD));
    }
}
