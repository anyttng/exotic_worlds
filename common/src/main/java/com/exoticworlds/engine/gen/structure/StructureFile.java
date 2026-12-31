package com.exoticworlds.engine.gen.structure;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.exoticworlds.ExoticWorlds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;

public record StructureFile(Optional<Component> title, List<Entry> structures, List<Group> groups) {
    public static final String DIRECTORY = ExoticWorlds.MODID;
    public static final String NAME = "structures";
    static final String FOLDER = NAME + "/";

    private static final String TITLE_KEY = "title";
    private static final String STRUCTURES_KEY = "structures";
    private static final String GROUPS_KEY = "groups";
    private static final String ID_KEY = "id";

    public static final Codec<StructureFile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.optionalFieldOf(TITLE_KEY).forGetter(StructureFile::title),
            Entry.CODEC.listOf().optionalFieldOf(STRUCTURES_KEY, List.of()).forGetter(StructureFile::structures),
            Group.CODEC.listOf().optionalFieldOf(GROUPS_KEY, List.of()).forGetter(StructureFile::groups))
            .apply(instance, StructureFile::new));

    public record Entry(ResourceKey<Structure> id, Optional<Component> title) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.STRUCTURE).fieldOf(ID_KEY).forGetter(Entry::id),
                ComponentSerialization.CODEC.optionalFieldOf(TITLE_KEY).forGetter(Entry::title))
                .apply(instance, Entry::new));
    }

    public record Group(Component title, List<Entry> structures) {
        static final Codec<Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf(TITLE_KEY).forGetter(Group::title),
                Entry.CODEC.listOf().fieldOf(STRUCTURES_KEY).forGetter(Group::structures))
                .apply(instance, Group::new));
    }

    StructureFile keeping(Predicate<Entry> isKept) {
        return new StructureFile(this.title, this.structures.stream().filter(isKept).toList(),
                this.groups.stream()
                        .map(group -> new Group(group.title(), group.structures().stream().filter(isKept).toList()))
                        .toList());
    }
}
