package com.exoticworlds.compat.journeymap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.world.phys.Vec3;

import journeymap.client.model.block.BlockCoordIntPair;

public final class SlopeOffsets {
    private static final IdentityHashMap<Collection<BlockCoordIntPair>, Map<FoldOrientation, List<BlockCoordIntPair>>> TURNED =
            new IdentityHashMap<>();

    public static synchronized Collection<BlockCoordIntPair> inClientFrame(Collection<BlockCoordIntPair> offsets,
            FoldOrientation toCanonical) {
        if (toCanonical.isIdentity()) {
            return offsets;
        }

        Map<FoldOrientation, List<BlockCoordIntPair>> byTurn =
                TURNED.computeIfAbsent(offsets, _ -> new EnumMap<>(FoldOrientation.class));
        List<BlockCoordIntPair> turned = byTurn.get(toCanonical);
        if (turned == null || turned.size() != offsets.size()) {
            turned = new ArrayList<>(offsets.size());
            for (BlockCoordIntPair offset : offsets) {
                int[] client = clientOffset(toCanonical, offset.x, offset.z);
                turned.add(new BlockCoordIntPair(client[0], client[1]));
            }

            byTurn.put(toCanonical, turned);
        }

        return turned;
    }

    static int[] clientOffset(FoldOrientation toCanonical, int canonicalDx, int canonicalDz) {
        Vec3 client = toCanonical.inverse().applyToDelta(new Vec3(canonicalDx, 0.0, canonicalDz));
        return new int[] {(int) client.x, (int) client.z};
    }

    private SlopeOffsets() {
    }
}
