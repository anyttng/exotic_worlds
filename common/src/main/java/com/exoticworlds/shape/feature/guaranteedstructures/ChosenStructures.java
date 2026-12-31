package com.exoticworlds.shape.feature.guaranteedstructures;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.exoticworlds.core.registry.ResourceKeys;
import com.mojang.serialization.Codec;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

public record ChosenStructures(Set<ResourceKey<Structure>> keys) {
    public static final ChosenStructures NONE = new ChosenStructures(Set.of());

    static final ChosenStructures FORTRESS_AND_BASTION =
            new ChosenStructures(Set.of(BuiltinStructures.FORTRESS, BuiltinStructures.BASTION_REMNANT));

    static final Codec<ChosenStructures> CODEC = ResourceKey.codec(Registries.STRUCTURE).listOf()
            .xmap(keys -> new ChosenStructures(Set.copyOf(keys)), ChosenStructures::sortedKeys);

    public ChosenStructures {
        keys = Set.copyOf(keys);
    }

    public boolean contains(ResourceKey<Structure> structure) {
        return this.keys.contains(structure);
    }

    public ChosenStructures with(ResourceKey<Structure> structure, boolean isChosen) {
        Set<ResourceKey<Structure>> changed = new HashSet<>(this.keys);
        if (isChosen) {
            changed.add(structure);
        } else {
            changed.remove(structure);
        }

        return new ChosenStructures(changed);
    }

    private List<ResourceKey<Structure>> sortedKeys() {
        return this.keys.stream().sorted(Comparator.comparing(ResourceKeys::toIdText)).toList();
    }
}
