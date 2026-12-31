package com.exoticworlds.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ForeignFrames {
    private static final List<ForeignFrameSource> SOURCES = new CopyOnWriteArrayList<>();

    private static final StartupRegistry<Class<? extends WorldFold>,
            BiFunction<WorldFold, List<ForeignFrame>, ForeignFrameFold>> FRAMED_FOLDS =
            new StartupRegistry<>("Foreign frame folds");

    public static void register(ForeignFrameSource source) {
        SOURCES.add(source);
    }

    public static <F extends WorldFold> void registerFold(Class<F> bareType,
            BiFunction<F, List<ForeignFrame>, ForeignFrameFold> framedFold) {
        FRAMED_FOLDS.register(bareType, (bare, frames) -> framedFold.apply(bareType.cast(bare), frames));
    }

    public static WorldFold frameFold(WorldFold bare, Level level) {
        return withFrames(bare, of(level));
    }

    public static WorldFold frameFoldBeforeLevel(WorldFold bare) {
        return withFrames(bare, getFramesBeforeLevel());
    }

    private static WorldFold withFrames(WorldFold bare, List<ForeignFrame> frames) {
        BiFunction<WorldFold, List<ForeignFrame>, ForeignFrameFold> framedFold =
                frames.isEmpty() ? null : FRAMED_FOLDS.getEntries().get(bare.getClass());
        return framedFold == null ? bare : framedFold.apply(bare, frames);
    }

    public static boolean isForeignBlock(WorldFold fold, Direction.Axis axis, double blockCoord) {
        return fold instanceof ForeignFrameFold framed && framed.isForeignBlock(axis, blockCoord);
    }

    public static boolean isMeetingForeignBlocks(WorldFold fold, Direction.Axis axis, double fromBlock,
            double toBlock) {
        return fold instanceof ForeignFrameFold framed && framed.isMeetingForeignBlocks(axis, fromBlock, toBlock);
    }

    public static boolean isForeignChunk(WorldFold fold, Direction.Axis axis, int chunkCoord) {
        return fold instanceof ForeignFrameFold framed && framed.isForeignChunk(axis, chunkCoord);
    }

    private static List<ForeignFrame> of(Level level) {
        return collectFrames(source -> source.frameOf(level));
    }

    private static List<ForeignFrame> getFramesBeforeLevel() {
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
