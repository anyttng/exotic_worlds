package com.exoticworlds.core.fold;

import java.util.List;

import org.jspecify.annotations.Nullable;

public interface OutlinedFold extends WorldFold {

    record Segment(int fromX, int fromZ, int toX, int toZ) {
    }

    static @Nullable OutlinedFold of(@Nullable WorldFold fold) {
        return fold instanceof OutlinedFold outlined ? outlined : null;
    }

    List<Segment> getOutline();
}
