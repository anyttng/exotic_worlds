package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.InterpretedDensity;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidEdge;
import com.exoticworlds.engine.noise.DensityFunctionChildren;
import com.exoticworlds.mixin.BiomeSourceAccessor;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

final class SeamCauseSearch {
    private static final String VANILLA_PACKAGE = "net.minecraft.";

    private static final List<String> NOISE_CLASSES = Stream.of(PerlinNoise.class,
            NormalNoise.class, SimplexNoise.class, BlendedNoise.class, ImprovedNoise.class)
            .map(Class::getName)
            .toList();

    record Point(int x, int y, int z) {
    }

    record Lap(Direction.Axis axis, int shiftX, int shiftZ) implements SeamPassage {
        static final int[] SAMPLE_X = {0, 100, 255};
        static final int[] SAMPLE_Z = {0, 137, -211};

        private static final int SAMPLE_Y = 64;

        private static final List<Point> SAMPLES = samplesOf();

        private static List<Point> samplesOf() {
            List<Point> samples = new ArrayList<>();
            for (int z : SAMPLE_Z) {
                for (int x : SAMPLE_X) {
                    samples.add(new Point(x, SAMPLE_Y, z));
                }
            }

            return List.copyOf(samples);
        }

        static List<Lap> of(TranslationLattice lattice) {
            List<Lap> laps = new ArrayList<>();
            if (lattice.getX().isLooped()) {
                laps.add(new Lap(Direction.Axis.X, lattice.getX().domainLength, 0));
            }

            if (lattice.getZ().isLooped()) {
                laps.add(new Lap(Direction.Axis.Z, lattice.getSkew(), lattice.getZ().domainLength));
            }

            return laps;
        }

        @Override
        public List<Point> samples() {
            return SAMPLES;
        }

        @Override
        public Point away(Point point) {
            return new Point(point.x() + this.shiftX, point.y(), point.z() + this.shiftZ);
        }

        @Override
        public <T> T reading(Point at, Supplier<T> read) {
            return read.get();
        }

        @Override
        public @Nullable CuboidEdge edge() {
            return null;
        }

        int getWidthBlocks() {
            return this.axis == Direction.Axis.X ? this.shiftX : this.shiftZ;
        }
    }

    private record Found(DensityFunction node, @Nullable ResourceLocation holder) {
    }

    static List<SeamVerdict.Break> causesOf(Map<SeamField, List<Point>> broken, SeamPassage passage,
            RandomState state, WorldFold fold, BiomeSource biomes) {
        SeamField brokenClimate = broken.keySet().stream().filter(SeamField::isClimate).findFirst().orElse(null);
        List<SeamVerdict.Break> breaks = new ArrayList<>();
        broken.forEach((field, points) -> {
            DensityFunction root = field.getDensity(state.router());
            SeamCause cause;
            if (root != null) {
                cause = densityCause(root, points, passage, fold);
            } else if (brokenClimate != null) {
                cause = new SeamCause.Follows(brokenClimate.getId());
            } else {
                cause = biomeSourceCause(biomes);
            }

            breaks.add(new SeamVerdict.Break(field.getId(), cause, passage.edge()));
        });
        return breaks;
    }

    static SeamCause densityCause(DensityFunction root, List<Point> points, SeamPassage passage,
            WorldFold fold) {
        return new Search(fold, passage, points).causeUnder(root);
    }

    static SeamCause.Generator generatorCause(ChunkGenerator generator) {
        ResourceLocation type = generator.getTypeNameForDataFixer().map(ResourceKey::location).orElse(null);
        return type != null
                ? new SeamCause.Generator(type.toString(), type.getNamespace())
                : new SeamCause.Generator(generator.getClass().getName(), null);
    }

    private static SeamCause biomeSourceCause(BiomeSource biomes) {
        ResourceLocation type = BuiltInRegistries.BIOME_SOURCE.getKey(((BiomeSourceAccessor) biomes).exotic_worlds$getCodec());
        return type != null
                ? new SeamCause.Biomes(type.toString(), type.getNamespace())
                : new SeamCause.Biomes(biomes.getClass().getName(), null);
    }

    private static final class Search {
        private final WorldFold fold;
        private final SeamPassage passage;
        private final List<Point> points;
        private final IdentityHashMap<DensityFunction, Boolean> breaks = new IdentityHashMap<>();

        Search(WorldFold fold, SeamPassage passage, List<Point> points) {
            this.fold = fold;
            this.passage = passage;
            this.points = points;
        }

        SeamCause causeUnder(DensityFunction root) {
            Found found = this.deepest(root, null);
            return found != null ? causeOf(found) : new SeamCause.NotFound();
        }

        private @Nullable Found deepest(DensityFunction node, @Nullable ResourceLocation holder) {
            if (!this.breaks.computeIfAbsent(node, this::isBreakingAcross)) {
                return null;
            }

            ResourceLocation enclosing = holderKeyOf(node, holder);
            for (DensityFunction child : childrenOf(node)) {
                Found found = this.deepest(child, enclosing);
                if (found != null) {
                    return found;
                }
            }

            return new Found(node, holder);
        }

        private boolean isBreakingAcross(DensityFunction node) {
            for (Point point : this.points) {
                if (this.passage.isDifferentAt(node, this.fold, point)) {
                    return true;
                }
            }

            return false;
        }
    }

    private static List<DensityFunction> childrenOf(DensityFunction node) {
        if (node instanceof InterpretedDensity compiled) {
            DensityFunction interpreted = compiled.exotic_worlds$getInterpreted();
            return interpreted != null ? List.of(interpreted) : List.of();
        }

        return DensityFunctionChildren.of(node);
    }

    private static @Nullable ResourceLocation holderKeyOf(DensityFunction node, @Nullable ResourceLocation enclosing) {
        if (node instanceof DensityFunctions.HolderHolder(Holder<DensityFunction> holder)) {
            return holder.unwrapKey().map(ResourceKey::location).orElse(enclosing);
        }

        return enclosing;
    }

    private static SeamCause causeOf(Found found) {
        DensityFunction node = found.node();
        ResourceLocation holderKey = found.holder();
        String holder = holderKey != null ? holderKey.toString() : null;
        ResourceLocation type = typeKeyOf(node);
        String className = node.getClass().getName();
        boolean isVanilla = type != null
                ? type.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
                : className.startsWith(VANILLA_PACKAGE);
        List<String> candidates = isVanilla
                ? AppliedMixins.foreignOn(Stream.concat(Stream.of(className), NOISE_CLASSES.stream()).toList())
                : List.of();
        return new SeamCause.Node(type != null ? type.toString() : className, holder,
                type != null ? type.getNamespace() : null, isVanilla, candidates);
    }

    private static @Nullable ResourceLocation typeKeyOf(DensityFunction node) {
        try {
            return BuiltInRegistries.DENSITY_FUNCTION_TYPE.getKey(node.codec().codec());
        } catch (UnsupportedOperationException noCodec) {
            ExoticWorlds.LOGGER.debug("[ew/edge] node_without_type class={}", node.getClass().getName());
            return null;
        }
    }

    private SeamCauseSearch() {
    }
}
