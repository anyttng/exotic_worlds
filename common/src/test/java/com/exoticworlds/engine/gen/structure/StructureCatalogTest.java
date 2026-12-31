package com.exoticworlds.engine.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.registry.ResourceKeys;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

class StructureCatalogTest {
    private static final String VANILLA_FILE = "/data/exotic_worlds/exotic_worlds/structures/minecraft.json";

    private static final String MOD_FILE = """
            {
              "title": "Mod A",
              "structures": [ { "id": "mod_a:lighthouse", "title": "The Lighthouse" } ],
              "groups": [
                {
                  "title": "Castles",
                  "structures": [
                    { "id": "mod_a:snowy_castle" },
                    { "id": "mod_a:ruined_castle", "title": "Ruined Castle" },
                    { "id": "mod_a:not_in_this_dimension" }
                  ]
                }
              ]
            }
            """;

    @Test
    void aFileNamesItsModItsGroupsAndItsStructuresInItsOwnOrder() {
        StructureCatalog catalog = catalogOf(Map.of("mod_a", parse(MOD_FILE)));

        assertEquals(List.of("Mod A: The Lighthouse; Castles[Snowy Castle, Ruined Castle]"),
                describe(catalog.sectionsOf(List.of(listed("mod_a:ruined_castle", "mod_a:castles"),
                        listed("mod_a:snowy_castle", "mod_a:castles"),
                        listed("mod_a:lighthouse", "mod_a:lighthouses")))));
    }

    @Test
    void aGroupWithOneStructureHereHasNoHeading() {
        StructureCatalog catalog = catalogOf(Map.of("mod_a", parse(MOD_FILE)));

        assertEquals(List.of("Mod A: Ruined Castle"),
                describe(catalog.sectionsOf(List.of(listed("mod_a:ruined_castle", "mod_a:castles")))));
    }

    @Test
    void aStructureNoFileNamesIsGroupedByItsSet() {
        StructureCatalog catalog = catalogOf(Map.of());

        assertEquals(List.of("Mod B: Lava Forge; Wizard Towers[Fire Tower, Ice Tower]"),
                describe(catalog.sectionsOf(List.of(listed("mod_b:ice_tower", "mod_b:wizard_towers"),
                        listed("mod_b:fire_tower", "mod_b:wizard_towers"),
                        listed("mod_b:lava_forge", "mod_b:forges")))));
    }

    @Test
    void minecraftStandsFirstAndAStructureInTwoFilesStaysWithTheFirst() {
        StructureCatalog catalog = catalogOf(Map.of(
                "another_mod", parse("""
                        { "title": "Another Mod", "structures": [ { "id": "minecraft:igloo", "title": "Stolen" } ] }
                        """),
                "minecraft", parse("""
                        { "title": "Minecraft", "structures": [ { "id": "minecraft:igloo", "title": "Igloo" } ] }
                        """)));

        assertEquals(List.of("Minecraft: Igloo", "Another Mod: Hut"),
                describe(catalog.sectionsOf(List.of(listed("another_mod:hut", "another_mod:huts"),
                        listed("minecraft:igloo", "minecraft:igloos")))));
    }

    @Test
    void theModsOwnFileWinsAndAnotherFileAboutItFillsTheRest() {
        StructureFile ours = parse("""
                {
                  "title": "Mod A by us",
                  "groups": [
                    {
                      "title": "Castles",
                      "structures": [
                        { "id": "mod_a:ruined_castle", "title": "Our Ruin" },
                        { "id": "mod_a:sand_castle", "title": "Sand Castle" }
                      ]
                    }
                  ]
                }
                """);
        StructureCatalog catalog = catalogOf(ShippedStructureFile.merge(List.of(
                new ShippedStructureFile("exotic_worlds", "mod_a", ours),
                new ShippedStructureFile("mod_a", "mod_a", parse(MOD_FILE)))));

        assertEquals(List.of("Mod A: Castles[Snowy Castle, Ruined Castle, Sand Castle]"),
                describe(catalog.sectionsOf(List.of(listed("mod_a:ruined_castle", "mod_a:castles"),
                        listed("mod_a:sand_castle", "mod_a:castles"),
                        listed("mod_a:snowy_castle", "mod_a:castles")))));
    }

    @Test
    void theFileNameSaysWhichModItIsAbout() {
        assertEquals(Optional.of("mod_a"), ShippedStructureFile.modOf("structures/mod_a"));
        assertEquals(Optional.empty(), ShippedStructureFile.modOf("positions"));
    }

    @Test
    void theShippedFileTitlesEachVanillaStructureOnceAndLeavesTheStrongholdOut() throws IOException {
        StructureFile file = parse(readVanillaFile());
        List<StructureFile.Entry> entries = Stream.concat(file.structures().stream(),
                file.groups().stream().flatMap(group -> group.structures().stream())).toList();

        assertEquals(entries.size(), entries.stream().map(StructureFile.Entry::id).distinct().count());
        assertEquals(entries.size(), entries.stream().filter(entry -> entry.title().isPresent()).count());
        for (var known : List.of(BuiltinStructures.FORTRESS, BuiltinStructures.BASTION_REMNANT,
                BuiltinStructures.END_CITY, BuiltinStructures.WOODLAND_MANSION, BuiltinStructures.VILLAGE_SNOWY)) {
            assertEquals(1, entries.stream().filter(entry -> entry.id().equals(known)).count(),
                    ResourceKeys.toIdText(known));
        }
        assertEquals(0, entries.stream().filter(entry -> entry.id().equals(BuiltinStructures.STRONGHOLD)).count());
    }

    private static JsonElement readVanillaFile() throws IOException {
        try (InputStream file = StructureCatalogTest.class.getResourceAsStream(VANILLA_FILE);
                InputStreamReader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }

    private static StructureCatalog catalogOf(Map<String, StructureFile> files) {
        return StructureCatalog.of(files, namespace -> Optional.empty());
    }

    private static StructureFile parse(String json) {
        return parse(JsonParser.parseString(json));
    }

    private static StructureFile parse(JsonElement json) {
        return StructureFile.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    private static StructureCatalog.Listed listed(String structure, String set) {
        return new StructureCatalog.Listed(ResourceKeys.tryParse(Registries.STRUCTURE, structure),
                ResourceKeys.tryParse(Registries.STRUCTURE_SET, set));
    }

    private static List<String> describe(List<StructureSection> sections) {
        return sections.stream().map(section -> section.title().getString() + ": " + section.groups().stream()
                .map(StructureCatalogTest::describe).collect(Collectors.joining("; "))).toList();
    }

    private static String describe(StructureSection.Group group) {
        String offers = group.offers().stream().map(offer -> offer.title().getString())
                .collect(Collectors.joining(", "));
        return group.title().map(title -> title.getString() + "[" + offers + "]").orElse(offers);
    }
}
