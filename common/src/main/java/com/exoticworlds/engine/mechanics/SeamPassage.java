package com.exoticworlds.engine.mechanics;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.network.chat.MutableComponent;

public interface SeamPassage {
    List<SeamPoint> samples();

    SeamPoint away(SeamPoint point);

    SeamPoint awayQuart(SeamPoint quart);

    <T> T reading(SeamPoint at, Supplier<T> read);

    boolean hasChunkTwin();

    MutableComponent describeBreak(String dimension, String field);
}
