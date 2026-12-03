package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.List;

import com.exoticworlds.accessors.FramedStructureStart;
import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class FramedStarts {
    public static List<StructureStart> framedToward(LevelAccessor level, List<StructureStart> starts, ChunkPos pos) {
        if (!(level instanceof WorldGenRegion region) || starts.isEmpty()) {
            return starts;
        }

        WorldFold fold = WorldLoopAttachments.getWrappedFold(((LevelHolder) region).exotic_worlds$getLevel());
        if (fold == null) {
            return starts;
        }

        List<StructureStart> framed = new ArrayList<>(starts.size());
        for (StructureStart start : starts) {
            StructureStart inFrame = ((FramedStructureStart) (Object) start).exotic_worlds$framedToward(region, fold, pos);
            if (inFrame != null) {
                framed.add(inFrame);
            }
        }

        return framed;
    }

    private FramedStarts() {
    }
}
