package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.slf4j.Logger;

import com.exoticworlds.accessors.BiomeZoomOwner;
import com.exoticworlds.accessors.PeriodicityMark;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPassages;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

public final class PeriodicityCheck {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int DENSITY_COLUMN_STEP = 8;

    private record Probe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
            Climate.Sampler sampler, WorldFold fold, SeamPassages passages) {
        private int samples() {
            return this.passages.getAll().stream().mapToInt(passage -> passage.samples().size()).sum();
        }
    }

    public static SeamVerdict verdictOf(ServerLevel level) {
        return cached(((PeriodicityMark) level).exotic_worlds$getSeamVerdict(), () -> check(level));
    }

    public static SeamVerdict fullVerdictOf(ServerLevel level) {
        return cached(((PeriodicityMark) level).exotic_worlds$getFullSeamVerdict(), () -> fullCheck(level));
    }

    static boolean isFullVerdictKnown(ServerLevel level) {
        return ((PeriodicityMark) level).exotic_worlds$getFullSeamVerdict().get() != null;
    }

    public static List<SeamVerdict> verdictsOf(MinecraftServer server) {
        return wrappedLevels(server).stream().map(PeriodicityCheck::verdictOf).toList();
    }

    public static List<SeamVerdict> fullVerdictsOf(MinecraftServer server) {
        return wrappedLevels(server).stream().map(PeriodicityCheck::fullVerdictOf).toList();
    }

    static List<ServerLevel> wrappedLevels(MinecraftServer server) {
        List<ServerLevel> levels = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            if (WorldLoopAttachments.getFold(level).isWrapped()) {
                levels.add(level);
            }
        }

        return levels;
    }

    private static SeamVerdict cached(AtomicReference<SeamVerdict> slot, Supplier<SeamVerdict> compute) {
        SeamVerdict known = slot.get();
        if (known != null) {
            return known;
        }

        synchronized (slot) {
            known = slot.get();
            if (known == null) {
                known = compute.get();
                slot.set(known);
            }

            return known;
        }
    }

    private static SeamVerdict check(ServerLevel level) {
        String levelName = level.dimension().location().toString();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        if (!GeneratorShapes.isTilingAtSeam(generator)) {
            LOGGER.info("[ew/world-loop] periodicity_skipped level={} generator={}",
                    levelName, generator.getClass().getSimpleName());
            return new SeamVerdict(level.dimension(), List.of(), SeamCauseSearch.generatorCause(generator), 0);
        }

        Probe probe = probeOf(level, generator, WorldLoopAttachments.getFold(level));
        Map<String, SeamVerdict.Break> breaks = new LinkedHashMap<>();
        int brokenSamples = 0;
        for (SeamPassage passage : probe.passages().getAll()) {
            Map<SeamField, List<SeamPoint>> broken = new LinkedHashMap<>();
            for (SeamPoint surface : passage.samples()) {
                if (trySampleBroken(probe, passage, surface, broken)) {
                    brokenSamples++;
                }
            }

            for (SeamVerdict.Break found : SeamCauseSearch.causesOf(broken, passage, probe.randomState(),
                    probe.fold(), generator.getBiomeSource())) {
                breaks.putIfAbsent(found.field(), found);
            }
        }

        SeamVerdict verdict = new SeamVerdict(level.dimension(), List.copyOf(breaks.values()), null, 0);
        report(levelName, probe, verdict, brokenSamples);
        return verdict;
    }

    private static SeamVerdict fullCheck(ServerLevel level) {
        SeamVerdict base = verdictOf(level);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        if (base.unchecked() != null || !(generator instanceof NoiseBasedChunkGenerator noise)) {
            return base;
        }

        Map<String, SeamVerdict.Break> twinBreaks = new LinkedHashMap<>();
        int twinsRead = readTwins(probeOf(level, generator, WorldLoopAttachments.getFold(level)), noise, twinBreaks);
        List<SeamVerdict.Break> breaks = new ArrayList<>(base.breaks());
        breaks.addAll(twinBreaks.values());
        return new SeamVerdict(level.dimension(), breaks, null, twinsRead);
    }

    private static Probe probeOf(ServerLevel level, ChunkGenerator generator, WorldFold fold) {
        RandomState randomState = level.getChunkSource().randomState();
        Climate.Sampler sampler = randomState.sampler();
        return new Probe(level, generator, randomState, sampler, fold, ShapeMechanics.of(fold).createSeamPassages());
    }

    private static int readTwins(Probe probe, NoiseBasedChunkGenerator generator,
            Map<String, SeamVerdict.Break> first) {
        int read = 0;
        for (LapTwinChunks.Inputs inputs : twinInputsOf(probe, generator)) {
            for (SeamPoint sample : inputs.passage().samples()) {
                LapTwinChunks.Reading reading = LapTwinChunks.read(inputs,
                        new ChunkPos(new BlockPos(sample.x(), 0, sample.z())));
                for (SeamVerdict.Break found : reading.breaks()) {
                    first.putIfAbsent(found.field(), found);
                }

                read += reading.isRead() ? 1 : 0;
            }
        }

        return read;
    }

    private static List<LapTwinChunks.Inputs> twinInputsOf(Probe probe, NoiseBasedChunkGenerator generator) {
        BiomeManager biomeManager = new BiomeManager(
                (quartX, quartY, quartZ) -> generator.getBiomeSource()
                        .getNoiseBiome(quartX, quartY, quartZ, probe.sampler()),
                BiomeManager.obfuscateSeed(probe.level().getSeed()));
        ((BiomeZoomOwner) biomeManager).exotic_worlds$setOwner(probe.level());
        return probe.passages().getAll().stream()
                .filter(SeamPassage::hasChunkTwin)
                .map(passage -> new LapTwinChunks.Inputs(probe.level(), generator, probe.randomState(), biomeManager,
                        probe.fold(), passage))
                .toList();
    }

    private static boolean trySampleBroken(Probe probe, SeamPassage passage, SeamPoint surface,
            Map<SeamField, List<SeamPoint>> broken) {
        boolean isColumnBroken = tryCollectColumn(probe, passage, surface, broken);
        boolean isClimateBroken = tryCollectClimate(probe, passage, surface, broken);
        boolean isBiomeBroken = tryCollectBiome(probe, passage, surface, broken);
        return isColumnBroken || isClimateBroken || isBiomeBroken;
    }

    private static boolean tryCollectColumn(Probe probe, SeamPassage passage, SeamPoint surface,
            Map<SeamField, List<SeamPoint>> broken) {
        OptionalInt brokenY = passage.hasChunkTwin()
                ? blockColumnBreak(probe, passage, surface)
                : densityColumnBreak(probe, passage, surface);
        if (brokenY.isEmpty()) {
            return false;
        }

        broken.computeIfAbsent(SeamField.COLUMN, ignored -> new ArrayList<>())
                .add(new SeamPoint(surface.x(), brokenY.getAsInt(), surface.z()));
        return true;
    }

    private static OptionalInt blockColumnBreak(Probe probe, SeamPassage passage, SeamPoint surface) {
        SeamPoint away = passage.away(surface);
        NoiseColumn here = probe.generator()
                .getBaseColumn(surface.x(), surface.z(), probe.level(), probe.randomState());
        NoiseColumn there = probe.generator()
                .getBaseColumn(away.x(), away.z(), probe.level(), probe.randomState());
        LevelHeightAccessor height = probe.level();
        for (int y = height.getMinBuildHeight(); y < height.getMaxBuildHeight(); y++) {
            if (here.getBlock(y) != there.getBlock(y)) {
                return OptionalInt.of(y);
            }
        }

        return OptionalInt.empty();
    }

    private static OptionalInt densityColumnBreak(Probe probe, SeamPassage passage,
            SeamPoint surface) {
        DensityFunction density = probe.randomState().router().finalDensity();
        LevelHeightAccessor height = probe.level();
        for (int y = height.getMinBuildHeight(); y < height.getMaxBuildHeight(); y += DENSITY_COLUMN_STEP) {
            if (SeamCauseSearch.isDifferentAcross(passage, density, probe.fold(),
                    new SeamPoint(surface.x(), y, surface.z()))) {
                return OptionalInt.of(y);
            }
        }

        return OptionalInt.empty();
    }

    private static boolean tryCollectClimate(Probe probe, SeamPassage passage, SeamPoint surface,
            Map<SeamField, List<SeamPoint>> broken) {
        List<SeamField> fields = climateBreaks(probe.sampler(), probe.fold(), passage, surface);
        for (SeamField field : fields) {
            broken.computeIfAbsent(field, ignored -> new ArrayList<>()).add(blockOf(quartOf(surface)));
        }

        return !fields.isEmpty();
    }

    static List<SeamField> climateBreaks(Climate.Sampler sampler, WorldFold fold, SeamPassage passage,
            SeamPoint surface) {
        SeamPoint away = passage.away(surface);
        SeamPoint quart = quartOf(surface);
        SeamPoint quartAway = quartOf(away);
        Climate.TargetPoint here = GenerationFoldContext.withFold(fold, () -> passage.reading(surface,
                () -> ClimateTargets.at(sampler, quart.x(), quart.y(), quart.z())));
        Climate.TargetPoint there = GenerationFoldContext.withFold(fold, () -> passage.reading(away,
                () -> ClimateTargets.at(sampler, quartAway.x(), quartAway.y(), quartAway.z())));
        List<SeamField> fields = new ArrayList<>();
        for (SeamField field : SeamField.values()) {
            if (field.isClimate() && field.getClimate(here) != field.getClimate(there)) {
                fields.add(field);
            }
        }

        return fields;
    }

    private static boolean tryCollectBiome(Probe probe, SeamPassage passage, SeamPoint surface,
            Map<SeamField, List<SeamPoint>> broken) {
        if (!biomeBreaks(probe.generator().getBiomeSource(), probe.sampler(), probe.fold(), passage, surface)) {
            return false;
        }

        broken.computeIfAbsent(SeamField.BIOME, ignored -> new ArrayList<>()).add(blockOf(quartOf(surface)));
        return true;
    }

    static boolean biomeBreaks(BiomeSource biomes, Climate.Sampler sampler, WorldFold fold, SeamPassage passage,
            SeamPoint surface) {
        SeamPoint quart = quartOf(surface);
        SeamPoint quartAway = passage.awayQuart(quart);
        SeamPoint blockAway = blockOf(quartAway);
        Holder<Biome> here = GenerationFoldContext.withFold(fold, () -> passage.reading(surface,
                () -> biomes.getNoiseBiome(quart.x(), quart.y(), quart.z(), sampler)));
        Holder<Biome> there = GenerationFoldContext.withFold(fold, () -> passage.reading(blockAway,
                () -> biomes.getNoiseBiome(quartAway.x(), quartAway.y(), quartAway.z(), sampler)));
        return !here.equals(there);
    }

    private static SeamPoint quartOf(SeamPoint block) {
        return new SeamPoint(QuartPos.fromBlock(block.x()), QuartPos.fromBlock(block.y()),
                QuartPos.fromBlock(block.z()));
    }

    private static SeamPoint blockOf(SeamPoint quart) {
        return new SeamPoint(QuartPos.toBlock(quart.x()), QuartPos.toBlock(quart.y()),
                QuartPos.toBlock(quart.z()));
    }

    private static void report(String levelName, Probe probe, SeamVerdict verdict, int brokenSamples) {
        int samples = probe.samples();
        if (!verdict.isBroken()) {
            LOGGER.info("[ew/world-loop] periodicity_ok level={} {} samples={}",
                    levelName, probe.passages().describe(), samples);
            return;
        }

        List<SeamPassage> broken = verdict.breaks().stream().map(SeamVerdict.Break::passage).toList();
        LOGGER.warn("[ew/world-loop] periodicity_broken level={} {} fields={} causes={} broken_samples={} samples={}",
                levelName, probe.passages().describeBroken(broken), verdict.getFields(), verdict.getCauses(), brokenSamples,
                samples);
    }

    private PeriodicityCheck() {
    }
}
