package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.core.option.ShapeOption;
import com.exoticworlds.core.option.ShapeOptionRegistry;

import net.minecraft.SharedConstants;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.dimension.LevelStem;

class DatapackTemplatesJsonTest {
    private static final String REPO_ROOT_PROPERTY = "toroidal.repoRoot";
    private static final String MINECRAFT_VERSION_PROPERTY = "toroidal.minecraftVersion";
    private static final String TEMPLATE_DIR = "docs/datapacks";
    private static final String PRESET_DIR = "data/my_pack/worldgen/world_preset";
    private static final String PACK_METADATA = "pack.mcmeta";

    private static final String TORUS = "torus";
    private static final String CYLINDER = "cylinder";

    private static final String GENERATOR_ID = "minecraft:noise";
    private static final String TORUS_ID = "exotic_worlds:torus";
    private static final String CYLINDER_ID = "exotic_worlds:cylinder";
    private static final int VANILLA_DIMENSIONS = 3;

    private static final String TEST_OPTION_PREFIX = "example_";

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void theTorusTemplateLoopsBothAxesAndStatesEveryWorldOption() throws IOException {
        assertTemplate(TORUS, FlatShape.Identification.TORUS, true);
    }

    @Test
    void theCylinderTemplateLoopsOneAxisAndStatesNoWorldOption() throws IOException {
        assertTemplate(CYLINDER, FlatShape.Identification.CYLINDER, false);
    }

    @Test
    void bothTemplatesDeclareTheDatapackFormatTheGameReads() throws IOException {
        int format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA).major();

        for (String template : List.of(TORUS, CYLINDER)) {
            JsonObject pack = readJson(templateDir(template).resolve(PACK_METADATA)).getAsJsonObject("pack");
            assertNotNull(pack, template + ": no pack object");
            assertEquals(format, pack.get("min_format").getAsInt(), template + ": min_format");
            assertEquals(format, pack.get("max_format").getAsInt(), template + ": max_format");
        }
    }

    private static void assertTemplate(String template, FlatShape.Identification identification, boolean statesOptions)
            throws IOException {
        Path preset = templateDir(template).resolve(PRESET_DIR).resolve(template + ".json");
        JsonObject dimensions = readJson(preset).getAsJsonObject("dimensions");
        assertNotNull(dimensions, template + ": no dimensions object");
        assertEquals(VANILLA_DIMENSIONS, dimensions.size(),
                template + ": expected exactly the three vanilla dimensions");

        assertDimension(template, dimensions, "minecraft:overworld", "minecraft:overworld", identification,
                statesOptions);
        assertDimension(template, dimensions, "minecraft:the_nether", "minecraft:nether", identification,
                statesOptions);
        FlatShape end = assertDimension(template, dimensions, "minecraft:the_end", "minecraft:end",
                identification, statesOptions);

        List<ShapeReport.Note> notes = end.getReport().getNotes(StemTerrain.ofKey(LevelStem.END), null);
        assertEquals(List.of(), notes, template);
    }

    private static FlatShape assertDimension(String template, JsonObject dimensions, String dimensionId,
            String noiseSettingsId, FlatShape.Identification identification, boolean statesOptions) {
        String context = template + " " + dimensionId;
        JsonObject dimension = dimensions.getAsJsonObject(dimensionId);
        assertNotNull(dimension, context + ": dimension missing");
        assertEquals(dimensionId, dimension.get("type").getAsString(), context + ": dimension type");

        JsonObject generator = dimension.getAsJsonObject("generator");
        assertEquals(GENERATOR_ID, generator.get("type").getAsString(), context + ": generator type");
        assertEquals(noiseSettingsId, generator.get("settings").getAsString(), context + ": noise settings");

        JsonObject stated = generator.getAsJsonObject(StampedGeneratorCodec.SHAPE_KEY);
        assertNotNull(stated, context + ": no " + StampedGeneratorCodec.SHAPE_KEY + " object");
        assertEquals(identification == FlatShape.Identification.TORUS ? TORUS_ID : CYLINDER_ID,
                stated.get(CarriedShape.ID_KEY).getAsString(), context + ": shape id");
        FlatShape shape = (FlatShape) CarriedShape.SHAPE_CODEC
                .parse(JsonOps.INSTANCE, stated.get(CarriedShape.WRAPPING_KEY))
                .getOrThrow(message -> new AssertionError(context + ": wrapping is refused: " + message));
        assertEquals(identification, shape.getIdentification(), context + ": identification");

        ShapeOptionRegistry.getAll().stream()
                .filter(option -> !option.key().startsWith(TEST_OPTION_PREFIX))
                .forEach(option -> assertOption(context, stated, option, statesOptions));

        return shape;
    }

    private static <V> void assertOption(String context, JsonObject shape, ShapeOption<V> option,
            boolean isStated) {
        JsonElement value = shape.get(option.key());
        if (!isStated) {
            assertNull(value, context + ": a cylinder states no " + option.key());
            return;
        }

        assertNotNull(value, context + ": " + option.key() + " is not stated");
        option.codec().parse(JsonOps.INSTANCE, value).getOrThrow(
                message -> new AssertionError(context + ": " + option.key() + " does not parse: " + message));
    }

    private static Path templateDir(String template) {
        String root = System.getProperty(REPO_ROOT_PROPERTY);
        assertNotNull(root, "the " + REPO_ROOT_PROPERTY + " system property names no repository root");
        String minecraftVersion = System.getProperty(MINECRAFT_VERSION_PROPERTY);
        assertNotNull(minecraftVersion, "the " + MINECRAFT_VERSION_PROPERTY + " system property names no game version");
        return Path.of(root, TEMPLATE_DIR, minecraftVersion, template);
    }

    private static JsonObject readJson(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "missing template file " + path);
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
