package com.exoticworlds.engine.net;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;

final class SupplementariesContexts {
    static TranslationContext anchoredAt(WorldFold fold, double x, double z, int viewDistanceChunks) {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(x, z, Level.OVERWORLD, fold);
        return new TranslationContext(fold, clientPosition, size -> {
            throw new UnsupportedOperationException();
        }, RegistryAccess.EMPTY, Level.OVERWORLD, viewDistanceChunks, viewDistanceChunks, entityId -> null, entityId -> null,
                () -> {}, false);
    }

    private SupplementariesContexts() {
    }
}
