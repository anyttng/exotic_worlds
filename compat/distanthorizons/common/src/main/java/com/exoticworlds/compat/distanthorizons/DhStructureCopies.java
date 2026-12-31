package com.exoticworlds.compat.distanthorizons;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.SectionPos;

public final class DhStructureCopies {
    private static final int START_REACH_CHUNKS = 8;

    public static List<WorldCopies.Copy> meeting(@Nullable WorldFold fold, int minX, int minZ, int maxX, int maxZ) {
        return WorldCopies.meeting(fold, firstBlock(minX), firstBlock(minZ), endBlock(maxX), endBlock(maxZ));
    }

    public static void addMoved(List<Object> structures, List<?> found, WorldCopies.Copy copy) {
        for (Object structure : found) {
            structures.add(copy.isIdentity()
                    ? structure
                    : ((DhMovableStructure) structure).exotic_worlds$movedBy(copy.dx(), copy.dz()));
        }
    }

    private static int firstBlock(int min) {
        return SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(min) - START_REACH_CHUNKS);
    }

    private static int endBlock(int max) {
        return SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(max) + START_REACH_CHUNKS + 1);
    }

    private DhStructureCopies() {
    }
}
