package com.exoticworlds.engine.noise.check;

import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.registry.ResourceKeys;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.carver.WorldCarver;

final class CarverCauseSearch {
    private static final String VANILLA_PACKAGE = "net.minecraft.";
    private static final String CARVER_CLASS = WorldCarver.class.getName();

    static SeamCause.@Nullable Node causeOf(IdentityHashMap<ConfiguredWorldCarver<?>, BitSet> here,
            IdentityHashMap<ConfiguredWorldCarver<?>, BitSet> there, Registry<ConfiguredWorldCarver<?>> carvers) {
        Set<ConfiguredWorldCarver<?>> all = Collections.newSetFromMap(new IdentityHashMap<>());
        all.addAll(here.keySet());
        all.addAll(there.keySet());
        return all.stream()
                .filter(carver -> !Objects.equals(here.get(carver), there.get(carver)))
                .map(carver -> nodeOf(carver, carvers))
                .min(Comparator.comparing(SeamCause.Node::isVanilla).thenComparing(SeamCause.Node::type))
                .orElse(null);
    }

    private static SeamCause.Node nodeOf(ConfiguredWorldCarver<?> carver, Registry<ConfiguredWorldCarver<?>> carvers) {
        ResourceKey<?> type = BuiltInRegistries.CARVER.getResourceKey(carver.worldCarver()).orElse(null);
        String holder = carvers.getResourceKey(carver).map(ResourceKeys::toIdText).orElse(null);
        String className = carver.worldCarver().getClass().getName();
        boolean isVanilla = type != null
                ? ResourceKeys.getNamespace(type).equals(ResourceKeys.VANILLA_NAMESPACE)
                : className.startsWith(VANILLA_PACKAGE);
        List<String> candidates = isVanilla
                ? AppliedMixins.foreignOn(List.of(className, CARVER_CLASS))
                : List.of();
        return new SeamCause.Node(type != null ? ResourceKeys.toIdText(type) : className, holder,
                type != null ? ResourceKeys.getNamespace(type) : null, isVanilla, candidates);
    }

    private CarverCauseSearch() {
    }
}
