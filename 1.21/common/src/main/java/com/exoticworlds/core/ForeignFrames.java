package com.exoticworlds.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ForeignFrames {
    private static final List<ForeignFrameSource> SOURCES = new CopyOnWriteArrayList<>();

    public static void register(ForeignFrameSource source) {
        SOURCES.add(source);
    }

    public static List<ForeignFrame> of(Level level) {
        return collectFrames(source -> source.frameOf(level));
    }

    public static List<ForeignFrame> getFramesBeforeLevel() {
        return collectFrames(ForeignFrameSource::getFrameBeforeLevel);
    }

    private static List<ForeignFrame> collectFrames(Function<ForeignFrameSource, Optional<ForeignFrame>> frame) {
        if (SOURCES.isEmpty()) {
            return List.of();
        }

        List<ForeignFrame> frames = new ArrayList<>(SOURCES.size());
        for (ForeignFrameSource source : SOURCES) {
            frame.apply(source).ifPresent(frames::add);
        }

        return List.copyOf(frames);
    }

    public static Vec3 seatInWorld(@Nullable Level level, Vec3 stored) {
        Vec3 seated = stored;
        for (ForeignFrameSource source : SOURCES) {
            seated = source.seatInWorld(level, seated);
        }

        return seated;
    }

    private ForeignFrames() {
    }
}
