package com.exoticworlds.compat.mapstitch;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

public interface MinimapCopyView {
    void exotic_worlds$setFold(@Nullable WorldFold fold);

    List<WorldCopies.Copy> exotic_worlds$getCopies();

    void exotic_worlds$lookAtCopy(WorldCopies.@Nullable Copy copy);
}
