package com.exoticworlds.core.gen;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;

public record StructureSection(Component title, List<Group> groups) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StructureSection> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, StructureSection::title,
            Group.STREAM_CODEC.apply(ByteBufCodecs.list()), StructureSection::groups,
            StructureSection::new);

    public StructureSection {
        groups = List.copyOf(groups);
    }

    public record Group(Optional<Component> title, List<Offer> offers) {
        static final StreamCodec<RegistryFriendlyByteBuf, Group> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.OPTIONAL_STREAM_CODEC, Group::title,
                Offer.STREAM_CODEC.apply(ByteBufCodecs.list()), Group::offers,
                Group::new);

        public Group {
            offers = List.copyOf(offers);
        }
    }

    public record Offer(ResourceKey<Structure> structure, Component title) {
        static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.STRUCTURE), Offer::structure,
                ComponentSerialization.STREAM_CODEC, Offer::title,
                Offer::new);
    }
}
