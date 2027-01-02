package com.exoticworlds.shape;

import java.util.List;
import java.util.Optional;

import com.exoticworlds.shape.cuboid.fold.CuboidFold;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.feature.compactbiomes.client.CompactBiomesView;
import com.exoticworlds.shape.feature.spawnpoint.client.ChosenSpawnView;
import com.exoticworlds.core.ForeignFrames;
import com.exoticworlds.core.registry.RegistrationBoundary;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.core.world.shape.ShapeKinds;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.engine.mechanics.ShapeMechanicsRegistry;
import com.exoticworlds.shape.cuboid.Cuboid;
import com.exoticworlds.shape.cuboid.CuboidMechanics;
import com.exoticworlds.core.world.shape.LegacyShapeIds;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;
import com.exoticworlds.shape.cylinder.Cylinder;
import com.exoticworlds.shape.dimension.AttachedFeatures;
import com.exoticworlds.shape.dimension.DeclaredShapes;
import com.exoticworlds.shape.dimension.DimensionShape;
import com.exoticworlds.core.feature.DimensionScope;
import com.exoticworlds.shape.feature.floatingcrumbs.FloatingCrumbs;
import com.exoticworlds.shape.feature.guaranteedland.GuaranteedLand;
import com.exoticworlds.shape.feature.guaranteedstructures.GuaranteedStructures;
import com.exoticworlds.shape.feature.guaranteedstructures.client.GuaranteedStructuresView;
import com.exoticworlds.shape.feature.spawnpoint.ChosenSpawn;
import com.exoticworlds.shape.flat.FlatMechanics;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.ForeignFrameDeckGroupFold;
import com.exoticworlds.shape.flat.fold.ForeignFrameLoopFold;
import com.exoticworlds.shape.flat.fold.WorldLoopFold;
import com.exoticworlds.shape.layout.LayoutShape;
import com.exoticworlds.shape.layout.client.LayoutShapeSetup;
import com.exoticworlds.shape.torus.Torus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.dimension.LevelStem;

public final class ShapeSetup {

    public static void registerAll(boolean isClient) {
        registerKinds();
        LegacyShapeIds.register(ShapeSetup::recognizeLegacy);
        registerMechanics();
        registerFeatures();
        if (isClient) {
            registerFeatureViews();
        }

        registerTorus();
        registerCylinder();
        registerCuboid();
        registerLayout(isClient);
    }

    private static void registerKinds() {
        ShapeKinds.register(FlatShape.KIND);
        ShapeKinds.register(CuboidShape.KIND);
    }

    private static void registerMechanics() {
        ShapeMechanicsRegistry.register(WorldLoopFold.class, FlatMechanics::new);
        ShapeMechanicsRegistry.register(DeckGroupFold.class, FlatMechanics::new);
        ShapeMechanicsRegistry.register(ForeignFrameLoopFold.class, FlatMechanics::new);
        ShapeMechanicsRegistry.register(ForeignFrameDeckGroupFold.class, FlatMechanics::new);
        ForeignFrames.registerFold(WorldLoopFold.class, ForeignFrameLoopFold::new);
        ForeignFrames.registerFold(DeckGroupFold.class, ForeignFrameDeckGroupFold::new);
        ShapeMechanicsRegistry.register(CuboidFold.class, CuboidMechanics::new);
        RegistrationBoundary.STARTUP.atFirstClose(
                () -> ShapeMechanicsRegistry.requireRegistered(ShapeKinds.getFoldTypes()));
    }

    private static void registerFeatures() {
        ChosenSpawn.FEATURE.register();
        CompactBiomes.FEATURE.register();
        GuaranteedLand.FEATURE.register();
        GuaranteedStructures.FEATURE.register();
        FloatingCrumbs.FEATURE.register();
    }

    private static void registerFeatureViews() {
        ChosenSpawnView.register();
        CompactBiomesView.register();
        GuaranteedStructuresView.register();
    }

    static void registerLayout(boolean isClient) {
        LayoutShape.register();
        if (isClient) {
            LayoutShapeSetup.register();
        }

        WorldShapes.registerSpawnMove(LayoutShape.ID,
                spawn -> LayoutShape.trySetOverworldValue(ChosenSpawn.FEATURE, spawn));
        RegistrationBoundary.STARTUP.atFirstClose(DeclaredShapes::warnOfUnknownShapes);
    }

    private static void registerTorus() {
        DeclaredShapes.register(Torus.SHAPE);
        DeclaredShapes.registerPresetDefault(Torus.SHAPE);
        AttachedFeatures.attach(DeclaredShapes.TORUS, ChosenSpawn.FEATURE, DimensionScope.of(List.of(LevelStem.OVERWORLD)));
        AttachedFeatures.attach(DeclaredShapes.TORUS, CompactBiomes.FEATURE, DimensionScope.ALL);
        AttachedFeatures.attach(DeclaredShapes.TORUS, GuaranteedLand.FEATURE, DimensionScope.of(List.of(LevelStem.OVERWORLD)));
        AttachedFeatures.attach(DeclaredShapes.TORUS, GuaranteedStructures.FEATURE, DimensionScope.ALL);
        AttachedFeatures.attach(DeclaredShapes.TORUS, FloatingCrumbs.FEATURE, DimensionScope.ALL);
    }

    private static void registerCylinder() {
        DeclaredShapes.register(Cylinder.SHAPE);
        AttachedFeatures.attach(DeclaredShapes.CYLINDER, ChosenSpawn.FEATURE, DimensionScope.of(List.of(LevelStem.OVERWORLD)));
        AttachedFeatures.attach(DeclaredShapes.CYLINDER, CompactBiomes.FEATURE, DimensionScope.ALL);
        AttachedFeatures.attach(DeclaredShapes.CYLINDER, FloatingCrumbs.FEATURE, DimensionScope.ALL);
    }

    private static void registerCuboid() {
        DeclaredShapes.register(Cuboid.SHAPE);
        AttachedFeatures.attach(DeclaredShapes.CUBOID, FloatingCrumbs.FEATURE, DimensionScope.ALL);
    }

    private static Optional<ResourceLocation> recognizeLegacy(ShapeModel spans) {
        if (!(spans instanceof FlatShape)) {
            return Optional.empty();
        }

        return DeclaredShapes.getAll().stream()
                .filter(shape -> shape.optionsFor(spans).isPresent())
                .map(DimensionShape::getId)
                .findFirst();
    }

    private ShapeSetup() {
    }
}
