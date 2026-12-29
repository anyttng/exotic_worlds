package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.InterpretedDensity;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.engine.noise.DensityFunctionChildren;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.mixin.BiomeSourceAccessor;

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

    private record Found(DensityFunction node, @Nullable ResourceLocation holder) {
    }

    static List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamPoint>> broken, SeamPassage passage,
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

            breaks.add(new SeamVerdict.Break(field.getId(), cause, passage));
        });
        return breaks;
    }

    static SeamCause densityCause(DensityFunction root, List<SeamPoint> points, SeamPassage passage,
            WorldFold fold) {
        return new Search(fold, passage, points).causeUnder(root);
    }

    static boolean isDifferentAcross(SeamPassage passage, DensityFunction node, WorldFold fold, SeamPoint point) {
        double here = computed(passage, node, fold, point);
        double there = computed(passage, node, fold, passage.away(point));
        return Double.doubleToLongBits(here) != Double.doubleToLongBits(there);
    }

    private static double computed(SeamPassage passage, DensityFunction node, WorldFold fold, SeamPoint at) {
        DensityFunction.FunctionContext context = new DensityFunction.SinglePointContext(at.x(), at.y(), at.z());
        return GenerationFoldContext.withFold(fold, () -> passage.reading(at, () -> node.compute(context)));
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
        private final List<SeamPoint> points;
        private final IdentityHashMap<DensityFunction, Boolean> breaks = new IdentityHashMap<>();

        Search(WorldFold fold, SeamPassage passage, List<SeamPoint> points) {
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
            for (SeamPoint point : this.points) {
                if (isDifferentAcross(this.passage, node, this.fold, point)) {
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
