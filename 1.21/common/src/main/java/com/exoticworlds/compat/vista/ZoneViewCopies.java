package com.exoticworlds.compat.vista;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.net.TranslationContext;
import com.exoticworlds.engine.seam.HeldArea;

import net.minecraft.world.level.ChunkPos;

public final class ZoneViewCopies {
    public static @Nullable ChunkPos owedZoneCopy(TranslationContext context, ChunkPos chunk) {
        ChunkPos viewCopy = context.viewSeat(chunk);
        for (HeldArea area : context.clientPosition().getHeldAreas()) {
            DeckTransformation zoneMove = area.moveOf(context.clientPosition(), context.fold(), chunk);
            if (zoneMove == null) {
                continue;
            }

            ChunkPos zoneCopy = zoneMove.apply(chunk);
            if (!zoneCopy.equals(viewCopy)) {
                return zoneCopy;
            }
        }

        return null;
    }

    private ZoneViewCopies() {
    }
}
