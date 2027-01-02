package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.accessors.ShapeStamp;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.StartupRegistrations;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

class StructureGenerateFoldTest {
    private static final ChunkPos CHUNK = new ChunkPos(3, 5);
    private static final CarriedShape OWN =
            new CarriedShape(null, ShapeFixtures.torus(32), ShapeOptions.DEFAULT);

    private static WorldFold bound;
    private static HolderLookup.Provider holders;

    @BeforeAll
    static void bootstrapVanilla() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        StartupRegistrations.options();
        holders = VanillaRegistries.createWorldLookup();
        bound = WorldFolds.of(ShapeFixtures.torus(64));
    }

    @Test
    void aGeneratorWithNoShapeKeepsTheFoldBoundOnTheThread() {
        assertSame(bound, GenerationFoldContext.withFold(bound, () -> foldSeenBy(generator())));
    }

    @Test
    void aGeneratorWithAShapeBindsItsOwnFold() {
        NoiseBasedChunkGenerator generator = generator();
        ((ShapeStamp) generator).exotic_worlds$stamp(OWN);

        assertSame(GeneratorShapes.getWrappedFold(generator),
                GenerationFoldContext.withFold(bound, () -> foldSeenBy(generator)));
    }

    @Test
    void aGeneratorWithNoShapeOnAnUnboundThreadSeesNoFold() {
        assertNull(foldSeenBy(generator()));
    }

    private static @Nullable WorldFold foldSeenBy(ChunkGenerator generator) {
        FoldRecorder structure = new FoldRecorder();
        structure.generate(Holder.direct(structure), Level.OVERWORLD, null, generator, generator.getBiomeSource(), null, null, null, 0L, CHUNK, 0,
                null, _ -> true);
        return structure.seen;
    }

    private static NoiseBasedChunkGenerator generator() {
        return new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                holders.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD));
    }

    private static final class FoldRecorder extends Structure {
        private @Nullable WorldFold seen;

        private FoldRecorder() {
            super(new StructureSettings(HolderSet.direct()));
        }

        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
            this.seen = GenerationFoldContext.getContext().getWrappedFold();
            return Optional.empty();
        }

        @Override
        public StructureType<?> type() {
            return StructureType.JIGSAW;
        }
    }
}
