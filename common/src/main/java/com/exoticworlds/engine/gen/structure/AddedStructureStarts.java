package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.AddedStartsHolder;
import com.exoticworlds.core.feature.ShapeFeatures;
import com.exoticworlds.core.feature.StructureStartsFeature;
import com.exoticworlds.core.gen.AddedStart;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.gen.StructurePick;
import com.exoticworlds.core.gen.StructureStartSet;
import com.exoticworlds.core.fold.transform.AxisExtent;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.mixin.StructureCheckAccessor;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

public final class AddedStructureStarts {
    public static final AddedStructureStarts NONE = new AddedStructureStarts(new Long2ObjectOpenHashMap<>(), Map.of(), List.of());

    private final Long2ObjectMap<List<StructureSet.StructureSelectionEntry>> byChunk;
    private final Map<StructurePlacement, List<AddedStart>> byPlacement;
    private final List<ResourceKey<Structure>> unplaced;

    private AddedStructureStarts(Long2ObjectMap<List<StructureSet.StructureSelectionEntry>> byChunk,
            Map<StructurePlacement, List<AddedStart>> byPlacement, List<ResourceKey<Structure>> unplaced) {
        this.byChunk = byChunk;
        this.byPlacement = byPlacement;
        this.unplaced = unplaced;
    }

    public static AddedStructureStarts of(ChunkGeneratorStructureState state, StructureCheck check,
            CarriedShape carried, ResourceKey<Level> level) {
        AddedStartsHolder holder = (AddedStartsHolder) (Object) state;
        AddedStructureStarts known = holder.exotic_worlds$getAddedStarts();
        if (known != null) {
            return known;
        }

        synchronized (holder) {
            known = holder.exotic_worlds$getAddedStarts();
            if (known == null) {
                ResourceKey<LevelStem> dimension = Registries.levelToLevelStem(level);
                List<StructureStartsFeature> features =
                        ShapeFeatures.activeAt(carried, dimension, StructureStartsFeature.class);
                known = features.isEmpty() ? NONE : compute(state, check, carried, dimension, features);
                holder.exotic_worlds$setAddedStarts(known);
                if (!known.unplaced.isEmpty()) {
                    UnplacedNotice.announce();
                }
            }

            return known;
        }
    }

    private static List<AddedStart> startsIn(StructureStartSet view, List<StructureStartsFeature> features) {
        List<AddedStart> starts = new ArrayList<>();
        for (StructureStartsFeature feature : features) {
            starts.addAll(feature.startsIn(view));
        }
        return starts;
    }

    public List<StructureSet.StructureSelectionEntry> getEntriesAt(ChunkPos chunk) {
        List<StructureSet.StructureSelectionEntry> placed = this.byChunk.get(ChunkPositions.pack(chunk));
        return placed != null ? placed : List.of();
    }

    List<ResourceKey<Structure>> getUnplaced() {
        return this.unplaced;
    }

    public List<AddedStart> of(StructurePlacement placement) {
        return this.byPlacement.getOrDefault(placement, List.of());
    }

    private static AddedStructureStarts compute(ChunkGeneratorStructureState state, StructureCheck check,
            CarriedShape carried, ResourceKey<LevelStem> dimension, List<StructureStartsFeature> features) {
        WorldFold fold = carried.getFold();
        Long2ObjectMap<List<StructureSet.StructureSelectionEntry>> byChunk = new Long2ObjectOpenHashMap<>();
        Map<StructurePlacement, List<AddedStart>> byPlacement = new HashMap<>();
        Map<ResourceKey<Structure>, Boolean> guarantees = new LinkedHashMap<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            SetView view = new SetView(state, check, fold, carried.getOptions(), dimension, set, guarantees);
            List<AddedStart> accepted = view.accepted(startsIn(view, features));
            if (accepted.isEmpty()) {
                continue;
            }

            byPlacement.computeIfAbsent(set.value().placement(), placement -> new ArrayList<>()).addAll(accepted);
            for (AddedStart added : accepted) {
                byChunk.computeIfAbsent(ChunkPositions.pack(added.chunk()), key -> new ArrayList<>())
                        .add(view.getEntry(added.structure()).orElseThrow());
            }
        }

        List<ResourceKey<Structure>> unplaced = guarantees.entrySet().stream()
                .filter(guarantee -> !guarantee.getValue())
                .map(Map.Entry::getKey)
                .toList();
        return new AddedStructureStarts(byChunk, byPlacement, unplaced);
    }

    static List<ChunkPos> pickedChunks(WorldFold fold, RandomSpreadStructurePlacement spread, long seed) {
        AxisExtent xExtent = fold.getExtentBlocks(Direction.Axis.X);
        AxisExtent zExtent = fold.getExtentBlocks(Direction.Axis.Z);
        if (xExtent == null || zExtent == null) {
            throw new IllegalStateException("Picks are enumerated only where the world ends on both horizontal axes");
        }

        int spacingChunks = spread.spacing();
        List<ChunkPos> picked = new ArrayList<>();
        for (int cellX = cellOf(xExtent.minBlock(), spacingChunks);
                cellX <= cellOf(xExtent.maxBlock(), spacingChunks); cellX++) {
            for (int cellZ = cellOf(zExtent.minBlock(), spacingChunks);
                    cellZ <= cellOf(zExtent.maxBlock(), spacingChunks); cellZ++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(seed, cellX * spacingChunks, cellZ * spacingChunks);
                if (!fold.isOver(chunk)) {
                    picked.add(chunk);
                }
            }
        }

        return picked;
    }

    private static int cellOf(int block, int spacingChunks) {
        return Math.floorDiv(SectionPos.blockToSectionCoord(block), spacingChunks);
    }

    private static final class SetView implements StructureStartSet {
        private final ChunkGeneratorStructureState state;
        private final StructureCheck check;
        private final WorldFold fold;
        private final ShapeOptions options;
        private final ResourceKey<LevelStem> dimension;
        private final Holder<StructureSet> set;
        private final Map<ResourceKey<Structure>, Boolean> guarantees;
        private @Nullable List<StructurePick> picks;

        private SetView(ChunkGeneratorStructureState state, StructureCheck check, WorldFold fold,
                ShapeOptions options, ResourceKey<LevelStem> dimension, Holder<StructureSet> set,
                Map<ResourceKey<Structure>, Boolean> guarantees) {
            this.dimension = dimension;
            this.state = state;
            this.check = check;
            this.fold = fold;
            this.options = options;
            this.set = set;
            this.guarantees = guarantees;
        }

        @Override
        public WorldFold getFold() {
            return this.fold;
        }

        @Override
        public ShapeOptions getOptions() {
            return this.options;
        }

        @Override
        public ResourceKey<LevelStem> getDimension() {
            return this.dimension;
        }

        @Override
        public Holder<StructureSet> getStructureSet() {
            return this.set;
        }

        @Override
        public List<StructurePick> getPicks() {
            if (this.picks == null) {
                this.picks = enumeratePicks();
            }

            return this.picks;
        }

        @Override
        public boolean hasBiomeFor(Holder<Structure> structure) {
            return !this.state.getPlacementsForStructure(structure).isEmpty();
        }

        @Override
        public boolean canStart(Holder<Structure> structure, ChunkPos chunk) {
            return ((StructureCheckAccessor) this.check).exotic_worlds$canCreateStructure(chunk, structure.value());
        }

        @Override
        public void reportGuarantee(Holder<Structure> structure, boolean isStanding) {
            structure.unwrapKey().ifPresent(key -> this.guarantees.merge(key, isStanding, Boolean::logicalOr));
        }

        private boolean isPicked(ChunkPos chunk) {
            return this.set.value().placement() instanceof RandomSpreadStructurePlacement spread
                    && spread.isStructureChunk(this.state, ChunkPositions.getX(chunk), ChunkPositions.getZ(chunk));
        }

        private List<StructurePick> enumeratePicks() {
            if (!(this.set.value().placement() instanceof RandomSpreadStructurePlacement spread)) {
                return List.of();
            }

            long seed = this.state.getLevelSeed();
            List<StructurePick> found = new ArrayList<>();
            for (ChunkPos chunk : pickedChunks(this.fold, spread, seed)) {
                if (isPicked(chunk)) {
                    found.add(new StructurePick(chunk, selected(seed, chunk)));
                }
            }

            return List.copyOf(found);
        }

        private Optional<Holder<Structure>> selected(long seed, ChunkPos chunk) {
            List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(this.set.value().structures());
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
            random.setLargeFeatureSeed(seed, ChunkPositions.getX(chunk), ChunkPositions.getZ(chunk));
            int total = 0;
            for (StructureSet.StructureSelectionEntry option : options) {
                total += option.weight();
            }

            while (!options.isEmpty()) {
                int choice = random.nextInt(total);
                int index = 0;
                for (StructureSet.StructureSelectionEntry option : options) {
                    choice -= option.weight();
                    if (choice < 0) {
                        break;
                    }

                    index++;
                }

                StructureSet.StructureSelectionEntry chosen = options.get(index);
                if (canStart(chosen.structure(), chunk)) {
                    return Optional.of(chosen.structure());
                }

                options.remove(index);
                total -= chosen.weight();
            }

            return Optional.empty();
        }

        private Optional<StructureSet.StructureSelectionEntry> getEntry(Holder<Structure> structure) {
            return this.set.value().structures().stream()
                    .filter(entry -> entry.structure().equals(structure))
                    .findFirst();
        }

        private List<AddedStart> accepted(List<AddedStart> proposed) {
            Set<AddedStart> seen = new HashSet<>();
            List<AddedStart> accepted = new ArrayList<>();
            for (AddedStart added : proposed) {
                String refusal = refusalOf(added);
                if (refusal != null) {
                    ExoticWorlds.LOGGER.warn("[ew/structure-starts] dropped structure={} chunk={} reason={}",
                            added.structure().getRegisteredName(), added.chunk(), refusal);
                } else if (seen.add(added)) {
                    accepted.add(added);
                }
            }

            return List.copyOf(accepted);
        }

        private @Nullable String refusalOf(AddedStart added) {
            if (this.fold.isOver(added.chunk())) {
                return "outside_bounds";
            }

            if (isPicked(added.chunk())) {
                return "picked_chunk";
            }

            return getEntry(added.structure()).isPresent() ? null : "not_in_set";
        }
    }
}
