package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;

import com.exoticworlds.accessors.BiomeZoomOwner;
import com.exoticworlds.accessors.PeriodicityMark;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.engine.fold.FoldedQuart;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;

public final class PeriodicityCheck {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int DENSITY_COLUMN_STEP = 8;

    private static final String LIST_SEPARATOR = ",";
    private static final String FACE_SEPARATOR = "-";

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
        String levelName = level.dimension().identifier().toString();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        if (!GeneratorShapes.isTilingAtSeam(generator)) {
            LOGGER.info("[ew/world-loop] periodicity_skipped level={} generator={}",
                    levelName, generator.getClass().getSimpleName());
            return new SeamVerdict(level.dimension(), List.of(), SeamCauseSearch.generatorCause(generator), 0);
        }

        PeriodicityProbe probe = probeOf(level, generator, WorldLoopAttachments.getFold(level));
        Map<String, SeamVerdict.Break> breaks = new LinkedHashMap<>();
        int brokenSamples = 0;
        for (SeamPassage passage : probe.passages()) {
            Map<SeamField, List<SeamCauseSearch.Point>> broken = new LinkedHashMap<>();
            for (SeamCauseSearch.Point surface : passage.samples()) {
                if (trySampleBroken(probe, passage, surface, broken)) {
                    brokenSamples++;
                }
            }

            for (SeamVerdict.Break found : probe.causesOf(broken, passage)) {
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

    private static PeriodicityProbe probeOf(ServerLevel level, ChunkGenerator generator, WorldFold fold) {
        return PeriodicityProbe.of(level, generator, level.getChunkSource().randomState(), fold, SeamPassage.of(fold));
    }

    private static int readTwins(PeriodicityProbe probe, NoiseBasedChunkGenerator generator,
            Map<String, SeamVerdict.Break> first) {
        int read = 0;
        for (LapTwinChunks.Inputs inputs : twinInputsOf(probe, generator)) {
            for (int z : SeamCauseSearch.Lap.SAMPLE_Z) {
                for (int x : SeamCauseSearch.Lap.SAMPLE_X) {
                    LapTwinChunks.Reading reading = LapTwinChunks.read(inputs,
                            ChunkPos.containing(new BlockPos(x, 0, z)));
                    for (SeamVerdict.Break found : reading.breaks()) {
                        first.putIfAbsent(found.field(), found);
                    }

                    read += reading.isRead() ? 1 : 0;
                }
            }
        }

        return read;
    }

    private static List<LapTwinChunks.Inputs> twinInputsOf(PeriodicityProbe probe, NoiseBasedChunkGenerator generator) {
        BiomeManager biomeManager = new BiomeManager(probe::getNoiseBiome,
                BiomeManager.obfuscateSeed(probe.level().getSeed()));
        ((BiomeZoomOwner) biomeManager).exotic_worlds$setOwner(probe.level());
        return lapsOf(probe).stream()
                .map(lap -> new LapTwinChunks.Inputs(probe.level(), generator, probe.randomState(), biomeManager,
                        probe.fold(), lap))
                .toList();
    }

    private static boolean trySampleBroken(PeriodicityProbe probe, SeamPassage passage, SeamCauseSearch.Point surface,
            Map<SeamField, List<SeamCauseSearch.Point>> broken) {
        boolean isColumnBroken = tryCollectColumn(probe, passage, surface, broken);
        boolean isClimateBroken = tryCollectClimate(probe, passage, surface, broken);
        boolean isBiomeBroken = tryCollectBiome(probe, passage, surface, broken);
        return isColumnBroken || isClimateBroken || isBiomeBroken;
    }

    private static boolean tryCollectColumn(PeriodicityProbe probe, SeamPassage passage, SeamCauseSearch.Point surface,
            Map<SeamField, List<SeamCauseSearch.Point>> broken) {
        OptionalInt brokenY = passage.edge() == null
                ? blockColumnBreak(probe, passage, surface)
                : densityColumnBreak(probe, passage, surface);
        if (brokenY.isEmpty()) {
            return false;
        }

        broken.computeIfAbsent(SeamField.COLUMN, _ -> new ArrayList<>())
                .add(new SeamCauseSearch.Point(surface.x(), brokenY.getAsInt(), surface.z()));
        return true;
    }

    private static OptionalInt blockColumnBreak(PeriodicityProbe probe, SeamPassage passage, SeamCauseSearch.Point surface) {
        SeamCauseSearch.Point away = passage.away(surface);
        var here = probe.generator()
                .getBaseColumn(surface.x(), surface.z(), probe.level(), probe.randomState());
        var there = probe.generator()
                .getBaseColumn(away.x(), away.z(), probe.level(), probe.randomState());
        LevelHeightAccessor height = probe.level();
        for (int y = height.getMinY(); y <= height.getMaxY(); y++) {
            if (here.getBlock(y) != there.getBlock(y)) {
                return OptionalInt.of(y);
            }
        }

        return OptionalInt.empty();
    }

    private static OptionalInt densityColumnBreak(PeriodicityProbe probe, SeamPassage passage,
            SeamCauseSearch.Point surface) {
        Predicate<SeamCauseSearch.Point> isDifferent = probe.densityDifference(passage);
        LevelHeightAccessor height = probe.level();
        for (int y = height.getMinY(); y <= height.getMaxY(); y += DENSITY_COLUMN_STEP) {
            if (isDifferent.test(new SeamCauseSearch.Point(surface.x(), y, surface.z()))) {
                return OptionalInt.of(y);
            }
        }

        return OptionalInt.empty();
    }

    private static boolean tryCollectClimate(PeriodicityProbe probe, SeamPassage passage, SeamCauseSearch.Point surface,
            Map<SeamField, List<SeamCauseSearch.Point>> broken) {
        List<SeamField> fields = climateBreaks(probe.sampler(), probe.fold(), passage, surface);
        for (SeamField field : fields) {
            broken.computeIfAbsent(field, _ -> new ArrayList<>()).add(blockOf(quartOf(surface)));
        }

        return !fields.isEmpty();
    }

    static List<SeamField> climateBreaks(Climate.Sampler sampler, WorldFold fold, SeamPassage passage,
            SeamCauseSearch.Point surface) {
        SeamCauseSearch.Point away = passage.away(surface);
        SeamCauseSearch.Point quart = quartOf(surface);
        SeamCauseSearch.Point quartAway = quartOf(away);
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

    private static boolean tryCollectBiome(PeriodicityProbe probe, SeamPassage passage, SeamCauseSearch.Point surface,
            Map<SeamField, List<SeamCauseSearch.Point>> broken) {
        if (!biomeBreaks(probe::getNoiseBiome, probe.fold(), passage, surface)) {
            return false;
        }

        broken.computeIfAbsent(SeamField.BIOME, _ -> new ArrayList<>()).add(blockOf(quartOf(surface)));
        return true;
    }

    static boolean biomeBreaks(NoiseBiomes biomes, WorldFold fold, SeamPassage passage,
            SeamCauseSearch.Point surface) {
        SeamCauseSearch.Point quart = quartOf(surface);
        SeamCauseSearch.Point quartAway = passage.edge() == null
                ? quartOf(passage.away(surface))
                : foldedQuart(fold, quart);
        SeamCauseSearch.Point blockAway = blockOf(quartAway);
        Holder<Biome> here = GenerationFoldContext.withFold(fold, () -> passage.reading(surface,
                () -> biomes.getNoiseBiome(quart.x(), quart.y(), quart.z())));
        Holder<Biome> there = GenerationFoldContext.withFold(fold, () -> passage.reading(blockAway,
                () -> biomes.getNoiseBiome(quartAway.x(), quartAway.y(), quartAway.z())));
        return !here.equals(there);
    }

    private static SeamCauseSearch.Point foldedQuart(WorldFold fold, SeamCauseSearch.Point quart) {
        long folded = FoldedQuart.fold(fold, quart.x(), quart.y(), quart.z());
        return new SeamCauseSearch.Point(FoldedQuart.x(folded), quart.y(), FoldedQuart.z(folded));
    }

    private static SeamCauseSearch.Point quartOf(SeamCauseSearch.Point block) {
        return new SeamCauseSearch.Point(QuartPos.fromBlock(block.x()), QuartPos.fromBlock(block.y()),
                QuartPos.fromBlock(block.z()));
    }

    private static SeamCauseSearch.Point blockOf(SeamCauseSearch.Point quart) {
        return new SeamCauseSearch.Point(QuartPos.toBlock(quart.x()), QuartPos.toBlock(quart.y()),
                QuartPos.toBlock(quart.z()));
    }

    private static void report(String levelName, PeriodicityProbe probe, SeamVerdict verdict, int brokenSamples) {
        if (probe.fold().getCuboidAtlas() != null) {
            reportEdges(levelName, probe, verdict, brokenSamples);
            return;
        }

        String axisName = lapsOf(probe).stream()
                .map(lap -> lap.axis().getName().toUpperCase(Locale.ROOT))
                .collect(Collectors.joining(LIST_SEPARATOR));
        String widthBlocks = lapsOf(probe).stream()
                .map(lap -> Integer.toString(lap.getWidthBlocks()))
                .collect(Collectors.joining(LIST_SEPARATOR));
        int samples = samplesOf(probe);
        if (!verdict.isBroken()) {
            LOGGER.info("[ew/world-loop] periodicity_ok level={} axis={} width_blocks={} samples={}",
                    levelName, axisName, widthBlocks, samples);
            return;
        }

        LOGGER.warn(
                "[ew/world-loop] periodicity_broken level={} axis={} width_blocks={} fields={} causes={} broken_samples={} samples={}",
                levelName, axisName, widthBlocks, verdict.getFields(), verdict.getCauses(), brokenSamples, samples);
    }

    private static void reportEdges(String levelName, PeriodicityProbe probe, SeamVerdict verdict, int brokenSamples) {
        int edges = probe.passages().size();
        if (!verdict.isBroken()) {
            LOGGER.info("[ew/world-loop] periodicity_ok level={} edges={} samples={}",
                    levelName, edges, samplesOf(probe));
            return;
        }

        String brokenEdges = verdict.breaks().stream()
                .map(SeamVerdict.Break::edge)
                .filter(Objects::nonNull)
                .map(edge -> edge.first() + FACE_SEPARATOR + edge.second())
                .distinct()
                .collect(Collectors.joining(LIST_SEPARATOR));
        LOGGER.warn(
                "[ew/world-loop] periodicity_broken level={} edges={} broken_edges={} fields={} causes={} broken_samples={} samples={}",
                levelName, edges, brokenEdges, verdict.getFields(), verdict.getCauses(), brokenSamples, samplesOf(probe));
    }

    private static List<SeamCauseSearch.Lap> lapsOf(PeriodicityProbe probe) {
        return probe.passages().stream()
                .filter(SeamCauseSearch.Lap.class::isInstance)
                .map(SeamCauseSearch.Lap.class::cast)
                .toList();
    }

    private static int samplesOf(PeriodicityProbe probe) {
        return probe.passages().stream().mapToInt(passage -> passage.samples().size()).sum();
    }

    private PeriodicityCheck() {
    }
}
