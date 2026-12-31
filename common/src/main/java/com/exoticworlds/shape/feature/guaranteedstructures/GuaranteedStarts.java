package com.exoticworlds.shape.feature.guaranteedstructures;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.gen.AddedStart;
import com.exoticworlds.core.gen.StructurePick;
import com.exoticworlds.core.gen.StructureStartSet;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;

final class GuaranteedStarts {
    private static final ChunkPos WORLD_ORIGIN = new ChunkPos(0, 0);
    private static final int OWN_CHUNK = 1;

    static List<AddedStart> starts(StructureStartSet set, ChosenStructures chosen) {
        List<Holder<Structure>> wanted = set.getStructureSet().value().structures().stream()
                .map(StructureSet.StructureSelectionEntry::structure)
                .filter(structure -> structure.unwrapKey().filter(chosen::contains).isPresent()
                        && set.hasBiomeFor(structure))
                .toList();
        if (wanted.isEmpty()) {
            return List.of();
        }

        PeriodicFold fold = PeriodicFold.of(set.getFold());
        if (fold == null || !fold.isLooped(Direction.Axis.X) || !fold.isLooped(Direction.Axis.Z)
                || !(set.getStructureSet().value().placement() instanceof RandomSpreadStructurePlacement spread)) {
            return List.of();
        }

        List<ChunkPos> taken = new ArrayList<>();
        Set<Holder<Structure>> present = new HashSet<>();
        for (StructurePick pick : set.getPicks()) {
            taken.add(pick.chunk());
            pick.structure().ifPresent(present::add);
        }

        return placeMissing(set, wanted, fold, spread, taken, present);
    }

    private static List<AddedStart> placeMissing(StructureStartSet set, List<Holder<Structure>> wanted,
            PeriodicFold fold, RandomSpreadStructurePlacement spread, List<ChunkPos> taken, Set<Holder<Structure>> present) {
        List<AddedStart> added = new ArrayList<>();
        int gapChunks = Math.max(spread.separation(), OWN_CHUNK);
        for (Holder<Structure> structure : wanted) {
            if (present.contains(structure)) {
                set.reportGuarantee(structure, true);
                continue;
            }

            ChunkPos chosen = firstFree(fold, chunk -> set.canStart(structure, chunk), taken, gapChunks);
            set.reportGuarantee(structure, chosen != null);
            if (chosen == null) {
                ExoticWorlds.LOGGER.warn("[ew/guaranteed-structures] no chunk in bounds takes structure={}",
                        structure.getRegisteredName());
                continue;
            }

            added.add(new AddedStart(structure, chosen));
            taken.add(chosen);
        }

        return added;
    }

    static @Nullable ChunkPos firstFree(PeriodicFold fold, Predicate<ChunkPos> canStart, List<ChunkPos> taken,
            int separation) {
        int xWidthChunks = fold.getWidthChunks(Direction.Axis.X);
        int zWidthChunks = fold.getWidthChunks(Direction.Axis.Z);
        ChunkPos origin = fold.fold(WORLD_ORIGIN);
        Set<ChunkPos> visited = new HashSet<>();
        int farthestRing = Math.max(xWidthChunks, zWidthChunks) / 2;
        for (int ring = 0; ring <= farthestRing; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }

                    ChunkPos chunk = fold.fold(
                            new ChunkPos(ChunkPositions.getX(origin) + dx, ChunkPositions.getZ(origin) + dz));
                    if (!visited.add(chunk) || isNearAny(fold, chunk, taken, separation)) {
                        continue;
                    }

                    if (canStart.test(chunk)) {
                        return chunk;
                    }
                }
            }
        }

        return null;
    }

    private static boolean isNearAny(WorldFold fold, ChunkPos chunk, List<ChunkPos> taken, int separation) {
        for (ChunkPos other : taken) {
            Vec3 delta = fold.foldDelta(cornerOf(chunk), cornerOf(other));
            if (Math.max(Math.abs(delta.x), Math.abs(delta.z)) < separation * SectionPos.SECTION_SIZE) {
                return true;
            }
        }

        return false;
    }

    private static Vec3 cornerOf(ChunkPos chunk) {
        return new Vec3(chunk.getMinBlockX(), 0.0, chunk.getMinBlockZ());
    }

    private GuaranteedStarts() {
    }
}
