package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class TranslationContextSeatTest {
    private static final int WIDTH_IN_CHUNKS = 32;
    private static final int WIDTH_BLOCKS = WIDTH_IN_CHUNKS * 16;
    private static final int VIEW_DISTANCE_CHUNKS = 12;

    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_IN_CHUNKS)));

    private static final Vec3 TARGET = new Vec3(240.5, 64.0, 10.5);
    private static final double ANCHOR_BESIDE_THE_TARGET = 240.0;
    private static final double ANCHOR_ACROSS_THE_SEAM = -240.0;

    private static TranslationContext contextAnchoredAt(double x) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(x, 0.0, Level.OVERWORLD, TORUS);
        return new TranslationContext(
                TORUS,
                clientPosition,
                size -> {
                    throw new UnsupportedOperationException();
                },
                RegistryAccess.EMPTY,
                Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS,
                VIEW_DISTANCE_CHUNKS,
                entityId -> null,
                entityId -> null,
                () -> {
                }, false);
    }

    @Test
    void theTransformationTowardAnAnchorBesideTheTargetIsTheIdentityItself() {
        assertSame(DeckTransformation.IDENTITY,
                contextAnchoredAt(ANCHOR_BESIDE_THE_TARGET).nearestCopyTransformation(TARGET));
    }

    @Test
    void theTransformationTowardAnAnchorAcrossTheSeamSeatsThePointInTheLappedCopy() {
        TranslationContext context = contextAnchoredAt(ANCHOR_ACROSS_THE_SEAM);
        assertEquals(TARGET.subtract(WIDTH_BLOCKS, 0.0, 0.0), context.nearestCopyTransformation(TARGET).apply(TARGET));
    }

    @Test
    void theTransformationSeatsThePointWhereTheContextSeatsIt() {
        TranslationContext context = contextAnchoredAt(ANCHOR_ACROSS_THE_SEAM);
        assertEquals(context.nearestCopy(TARGET), context.nearestCopyTransformation(TARGET).apply(TARGET));
    }
}
