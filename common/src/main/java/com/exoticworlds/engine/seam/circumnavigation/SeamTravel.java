package com.exoticworlds.engine.seam.circumnavigation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.exoticworlds.accessors.SeamTravelHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.LapGain;
import com.exoticworlds.engine.mechanics.ShapeMechanics;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SeamTravel {
    public record LapProgress(Map<String, Double> laps) {
        public static final LapProgress ZERO = new LapProgress(Map.of());

        static final Codec<LapProgress> CODEC =
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).xmap(LapProgress::new, LapProgress::laps);

        public LapProgress {
            laps = Map.copyOf(laps);
        }

        public double getBlocks(String lap) {
            return this.laps.getOrDefault(lap, 0.0);
        }
    }

    public record Step(Vec3 folded, Set<String> closed) {
        static final Step NONE = new Step(Vec3.ZERO, Set.of());

        public boolean isLapClosed() {
            return !closed.isEmpty();
        }
    }

    public static final Codec<SeamTravel> CODEC = Codec.unboundedMap(Level.RESOURCE_KEY_CODEC, LapProgress.CODEC)
            .xmap(SeamTravel::fromStored, travel -> travel.progress);

    private final Map<ResourceKey<Level>, LapProgress> progress = new HashMap<>();

    private @Nullable ResourceKey<Level> lastSpace;

    private @Nullable Vec3 lastPosition;

    private static SeamTravel fromStored(Map<ResourceKey<Level>, LapProgress> stored) {
        SeamTravel travel = new SeamTravel();
        travel.progress.putAll(stored);
        return travel;
    }

    public static SeamTravel of(ServerPlayer player) {
        return ((SeamTravelHolder) player).exotic_worlds$getTravel();
    }

    public LapProgress getProgressIn(ResourceKey<Level> space) {
        return progress.getOrDefault(space, LapProgress.ZERO);
    }

    public void copyFrom(SeamTravel other) {
        this.progress.clear();
        this.progress.putAll(other.progress);
    }

    public Step advance(@Nullable WorldFold fold, ResourceKey<Level> space, Vec3 position) {
        ResourceKey<Level> previousSpace = this.lastSpace;
        Vec3 previousPosition = this.lastPosition;
        this.lastSpace = space;
        this.lastPosition = position;

        if (fold == null || previousPosition == null || !space.equals(previousSpace)) {
            return Step.NONE;
        }

        Vec3 folded = fold.foldDelta(previousPosition, position);
        List<LapGain> gains = ShapeMechanics.of(fold).getLapMeter().measure(previousPosition, folded);
        return new Step(folded, addUp(space, gains));
    }

    private Set<String> addUp(ResourceKey<Level> space, List<LapGain> gains) {
        if (gains.isEmpty()) {
            return Set.of();
        }

        LapProgress before = getProgressIn(space);
        Map<String, Double> after = new HashMap<>(before.laps());
        Set<String> closed = new HashSet<>();
        for (LapGain gain : gains) {
            double traveled = gain.isAtZero() ? 0.0 : before.getBlocks(gain.lap()) + gain.blocks();
            if (!gain.isAtZero() && Math.abs(traveled) >= gain.lapBlocks()) {
                traveled -= Math.signum(traveled) * gain.lapBlocks();
                closed.add(gain.lap());
            }

            after.put(gain.lap(), traveled);
        }

        progress.put(space, new LapProgress(after));
        return closed;
    }
}
