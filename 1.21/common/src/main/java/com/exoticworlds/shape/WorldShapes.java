package com.exoticworlds.shape;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.core.registry.StartupRegistry;
import com.exoticworlds.engine.gen.ShapedDimensions;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.WorldDimensions;

public final class WorldShapes {
    private static final String NORMAL_PATH = "normal";

    private static final ResourceLocation NORMAL_ID = ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, NORMAL_PATH);

    public static final WorldShape NORMAL = WorldShape.of(NORMAL_ID, (registries, dimensions) -> dimensions);

    private static final StartupRegistry<ResourceLocation, WorldShape> SHAPES = new StartupRegistry<>("World shapes");

    private static final StartupRegistry<ResourceLocation, Predicate<SpawnPoint>> SPAWN_MOVES =
            new StartupRegistry<>("World shape spawn moves");

    private static WorldShape selected = NORMAL;

    public static void register(WorldShape shape) {
        SHAPES.register(shape.id(), shape);
    }

    public static void registerSpawnMove(ResourceLocation shapeId, Predicate<SpawnPoint> move) {
        SPAWN_MOVES.register(shapeId, move);
    }

    public static boolean tryMoveSpawn(SpawnPoint spawn) {
        Predicate<SpawnPoint> move = SPAWN_MOVES.getEntries().get(selected.id());
        return move != null && move.test(spawn);
    }

    public static List<WorldShape> getShapes() {
        return Stream.concat(Stream.of(NORMAL), SHAPES.getEntries().values().stream()).toList();
    }

    public static void select(WorldShape shape) {
        selected = shape;
    }

    public static void select(ResourceLocation id) {
        WorldShape shape = SHAPES.getEntries().get(id);
        if (shape == null) {
            throw new IllegalArgumentException("No world shape is registered under " + id);
        }

        selected = shape;
    }

    public static void resetToDefault() {
        selected = NORMAL;
        getShapes().forEach(shape -> shape.resetSettings().run());
    }

    public static void restoreFromExisting(RegistryAccess.Frozen registries, WorldDimensions dimensions) {
        for (WorldShape shape : getShapes()) {
            if (shape.fromExisting() != null && shape.fromExisting().tryAdopt(registries, dimensions)) {
                selected = shape;
                return;
            }
        }
    }

    public static WorldDimensions applyAtCreation(RegistryAccess.Frozen registries, WorldDimensions dimensions) {
        return selected.atCreation().apply(registries, ShapedDimensions.stripShapes(dimensions));
    }

    private WorldShapes() {
    }
}
