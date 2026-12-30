package com.exoticworlds.compat.create.client;

import com.exoticworlds.compat.map.MapCopyBudget;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.xaero.XaeroWorldMapFold;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.seam.MapSurfaceCopies.Copies;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class XaeroTrainMapCopies {
    public static Copies worldMapCopies(int minX, int maxX, int minZ, int maxZ) {
        WorldFold fold = XaeroWorldMapFold.getBrowsedFold();
        return new Copies(MapCopyBudget.reachLaps(fold, WorldCopies.meeting(fold, minX, minZ, maxX, maxZ)),
                BoundingBox.infinite());
    }

    private XaeroTrainMapCopies() {
    }
}
