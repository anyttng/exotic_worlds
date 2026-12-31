package com.exoticworlds.compat.eminus;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.level.LevelHeightAccessor;

public record FoldedSectionHeight(LevelHeightAccessor section, WorldFold fold)
        implements LevelHeightAccessor, FoldSource {
    @Override
    public int getHeight() {
        return section.getHeight();
    }

    @Override
    public int getMinY() {
        return section.getMinY();
    }

    @Override
    public @Nullable WorldFold exotic_worlds$getWrappedFold() {
        return fold.isWrapped() ? fold : null;
    }
}
