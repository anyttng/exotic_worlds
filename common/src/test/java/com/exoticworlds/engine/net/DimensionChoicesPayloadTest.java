package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.core.world.shape.DimensionTable;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

class DimensionChoicesPayloadTest {
    private static final RegistryAccess.Frozen REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final ResourceKey<LevelStem> ISLANDS =
            ResourceKeys.tryParse(Registries.LEVEL_STEM, "example_mod:islands");

    private static final double COORDINATE_SCALE = 1.0;

    private static final List<StructureSection> STRUCTURES = List.of(new StructureSection(Component.literal("Mod A"),
            List.of(new StructureSection.Group(Optional.of(Component.literal("Castles")), List.of(
                    new StructureSection.Offer(BuiltinStructures.IGLOO,
                            Component.translatableWithFallback("example.igloo", "Igloo")))))));

    @Test
    void aRowCarriesItsEndTerrainAndItsStructures() {
        DimensionChoicesPayload sent = new DimensionChoicesPayload(List.of(
                new DimensionChoicesPayload.Row(ISLANDS, Optional.empty(), DimensionTable.Entry.FROM_OVERWORLD,
                        COORDINATE_SCALE, true, STRUCTURES),
                new DimensionChoicesPayload.Row(LevelStem.NETHER, Optional.empty(),
                        DimensionTable.Entry.FROM_OVERWORLD, COORDINATE_SCALE, false, List.of())));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);

        DimensionChoicesPayload.STREAM_CODEC.encode(buffer, sent);

        assertEquals(sent, DimensionChoicesPayload.STREAM_CODEC.decode(buffer));
    }
}
