package com.exoticworlds.compat.railways;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.net.TranslationContext;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;

final class RailwaysContexts {
    static TranslationContext anchoredAt(WorldFold fold, double x, int viewDistanceChunks) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(x, 0.0, Level.OVERWORLD, fold);
        return new TranslationContext(fold, clientPosition, size -> {
            throw new UnsupportedOperationException();
        }, RegistryAccess.EMPTY, Level.OVERWORLD, viewDistanceChunks, viewDistanceChunks, entityId -> null,
                entityId -> null, () -> {
                }, false);
    }

    private RailwaysContexts() {
    }
}
