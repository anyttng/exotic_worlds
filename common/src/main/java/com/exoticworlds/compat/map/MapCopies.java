package com.exoticworlds.compat.map;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.settings.SettingsService;

public enum MapCopies {
    REPEATED,
    SINGLE;

    public static MapCopies of(@Nullable WorldFold fold) {
        return SettingsService.get().getSettings().mapCopies().on(fold);
    }

    public MapCopies on(@Nullable WorldFold fold) {
        return WorldCopies.isDrawnOnce(fold) ? REPEATED : this;
    }

    public boolean canDrawSeamLines() {
        return this == REPEATED;
    }

    public boolean isDrawingSeamLines() {
        return canDrawSeamLines() && SettingsService.get().getSettings().seamLines();
    }

    public static Optional<MapCopies> fromName(String name) {
        for (MapCopies copies : values()) {
            if (copies.name().equalsIgnoreCase(name.strip())) {
                return Optional.of(copies);
            }
        }

        return Optional.empty();
    }
}
