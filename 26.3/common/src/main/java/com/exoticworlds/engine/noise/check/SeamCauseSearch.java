package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.gen.DensityFunctionNodes;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.mixin.BiomeSourceAccessor;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.GradientNoise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

final class SeamCauseSearch {
    private static final String VANILLA_PACKAGE = "net.minecraft.";

    private static final List<String> NOISE_CLASSES = Stream.of(NoiseStack.class, PerlinNoise.class,
            NormalNoise.class, SimplexNoise.class, BlendedNoise.class, GradientNoise.class)
            .map(Class::getName)
            .toList();

    private record Found(DensityFunction node, @Nullable Identifier holder) {
    }

    static List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamPoint>> broken, SeamPassage passage,
            RandomState state, BiomeSource biomes) {
        SeamField brokenClimate = broken.keySet().stream().filter(SeamField::isClimate).findFirst().orElse(null);
        List<SeamVerdict.Break> breaks = new ArrayList<>();
        broken.forEach((field, points) -> {
            DensityFunction root = field.getDensity(state.router);
            SeamCause cause;
            if (root != null) {
                cause = densityCause(root, points, passage, state);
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
            RandomState state) {
        return new Search(state, passage, points).causeUnder(root);
    }

    static boolean isDifferentAcross(SeamPassage passage, DensitySampler sampler, SeamPoint point) {
        SeamPoint away = passage.away(point);
        float here = passage.reading(point,
                () -> sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, point.x(), point.y(), point.z()));
        float there = passage.reading(away,
                () -> sampler.sampleValue(SamplerContext.EMPTY_UNCACHED, away.x(), away.y(), away.z()));
        return Float.floatToIntBits(here) != Float.floatToIntBits(there);
    }

    static SeamCause.Generator generatorCause(ChunkGenerator generator) {
        Identifier type = generator.getTypeNameForDataFixer().orElse(null);
        return type != null
                ? new SeamCause.Generator(type.toString(), type.getNamespace())
                : new SeamCause.Generator(generator.getClass().getName(), null);
    }

    private static SeamCause biomeSourceCause(BiomeSource biomes) {
        Identifier type = BuiltInRegistries.BIOME_SOURCE.getKey(((BiomeSourceAccessor) biomes).exotic_worlds$getCodec());
        return type != null
                ? new SeamCause.Biomes(type.toString(), type.getNamespace())
                : new SeamCause.Biomes(biomes.getClass().getName(), null);
    }

    private static final class Search {
        private final RandomState state;
        private final SeamPassage passage;
        private final List<SeamPoint> points;
        private final IdentityHashMap<DensityFunction, Boolean> breaks = new IdentityHashMap<>();

        Search(RandomState state, SeamPassage passage, List<SeamPoint> points) {
            this.state = state;
            this.passage = passage;
            this.points = points;
        }

        SeamCause causeUnder(DensityFunction root) {
            Found found = this.deepest(root, null);
            return found != null ? causeOf(found) : new SeamCause.NotFound();
        }

        private @Nullable Found deepest(DensityFunction node, @Nullable Identifier holder) {
            if (!this.breaks.computeIfAbsent(node, this::isBreakingAcross)) {
                return null;
            }

            Identifier enclosing = holderKeyOf(node, holder);
            for (DensityFunction child : DensityFunctionNodes.getChildren(node)) {
                Found found = this.deepest(child, enclosing);
                if (found != null) {
                    return found;
                }
            }

            return new Found(node, holder);
        }

        private boolean isBreakingAcross(DensityFunction node) {
            DensitySampler sampler = this.state.getSampler(node);
            for (SeamPoint point : this.points) {
                if (isDifferentAcross(this.passage, sampler, point)) {
                    return true;
                }
            }

            return false;
        }
    }

    private static @Nullable Identifier holderKeyOf(DensityFunction node, @Nullable Identifier enclosing) {
        if (node instanceof DensityFunctions.HolderHolder(Holder<DensityFunction> holder)) {
            return holder.unwrapKey().map(ResourceKey::identifier).orElse(enclosing);
        }

        return enclosing;
    }

    private static SeamCause causeOf(Found found) {
        DensityFunction node = found.node();
        Identifier holderKey = found.holder();
        String holder = holderKey != null ? holderKey.toString() : null;
        Identifier type = typeKeyOf(node);
        String className = node.getClass().getName();
        boolean isVanilla = type != null
                ? type.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
                : className.startsWith(VANILLA_PACKAGE);
        List<String> candidates = isVanilla
                ? AppliedMixins.foreignOn(Stream.concat(Stream.of(className), NOISE_CLASSES.stream()).toList())
                : List.of();
        return new SeamCause.Node(type != null ? type.toString() : className, holder,
                type != null ? type.getNamespace() : null, isVanilla, candidates);
    }

    private static @Nullable Identifier typeKeyOf(DensityFunction node) {
        try {
            return BuiltInRegistries.DENSITY_FUNCTION_TYPE.getKey(node.codec());
        } catch (UnsupportedOperationException noCodec) {
            ExoticWorlds.LOGGER.debug("[ew/edge] node_without_type class={}", node.getClass().getName());
            return null;
        }
    }

    private SeamCauseSearch() {
    }
}
