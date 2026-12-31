package com.exoticworlds.compat.railways;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.net.TranslationContext;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.world.level.Level;

final class RailwaysContexts {
    static TranslationContext anchoredAt(WorldFold fold, double x, int viewDistanceChunks) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(x, 0.0, Level.OVERWORLD, null, fold);
        return new TranslationContext(fold, clientPosition, size -> {
            throw new UnsupportedOperationException();
        }, Level.OVERWORLD, viewDistanceChunks, viewDistanceChunks, entityId -> null,
                entityId -> null, () -> {
                }, false);
    }

    private RailwaysContexts() {
    }
}
