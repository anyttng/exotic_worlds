package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.engine.mechanics.SeamPassage;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record SeamVerdict(ResourceKey<Level> dimension, List<Break> breaks,
        SeamCause.@Nullable Generator unchecked, int twinsRead) {
    private static final String FINGERPRINT_SEPARATOR = "|";
    private static final String LIST_SEPARATOR = ",";
    private static final String CAUSE_SEPARATOR = "=";

    public record Break(String field, SeamCause cause, SeamPassage passage) {
    }

    public boolean isBroken() {
        return !this.breaks.isEmpty();
    }

    public String getFields() {
        return this.breaks.stream().map(Break::field).collect(Collectors.joining(LIST_SEPARATOR));
    }

    public String getCauses() {
        return this.breaks.stream()
                .map(broken -> broken.field() + CAUSE_SEPARATOR + broken.cause().getKey())
                .collect(Collectors.joining(LIST_SEPARATOR));
    }

    public String getFingerprint() {
        return ResourceKeys.toIdText(this.dimension) + FINGERPRINT_SEPARATOR + this.getCauses();
    }
}
