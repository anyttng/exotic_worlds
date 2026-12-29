package com.exoticworlds.shape.cuboid.seam;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.exoticworlds.core.fold.WorldFold.Folded;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.core.fold.cuboid.CuboidFace.BoxVector;
import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.LapGain;
import com.exoticworlds.engine.mechanics.LapMeter;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class BandLapMeter implements LapMeter {
    private enum Band {
        AROUND_A("around_a"),
        AROUND_B("around_b"),
        AROUND_C("around_c");

        private final String lap;

        Band(String lap) {
            this.lap = lap;
        }

        int componentOf(BoxVector direction) {
            return switch (this) {
                case AROUND_A -> direction.a();
                case AROUND_B -> direction.b();
                case AROUND_C -> direction.c();
            };
        }
    }

    private static final int BAND_SIDES = 2;

    private final CuboidFold fold;

    private final Map<Band, Integer> lapBlocks;

    public BandLapMeter(CuboidFold fold) {
        this.fold = fold;
        this.lapBlocks = lapBlocksOf(fold.getCuboidAtlas());
    }

    @Override
    public List<LapGain> measure(Vec3 from, Vec3 step) {
        Folded<Vec3> seat = this.fold.foldOriented(from);
        CuboidFace face = this.fold.getCuboidAtlas()
                .faceAt(Mth.floor(seat.value().x), Mth.floor(seat.value().z));
        if (face == null) {
            return List.of();
        }

        Vec3 onFace = seat.orientation().applyToDelta(step);
        List<LapGain> gains = new ArrayList<>();
        for (Band band : Band.values()) {
            gains.add(gainAround(band, face, onFace));
        }

        return gains;
    }

    private LapGain gainAround(Band band, CuboidFace face, Vec3 onFace) {
        int alongX = band.componentOf(face.alongX());
        int alongZ = band.componentOf(face.alongZ());
        boolean isCap = alongX == 0 && alongZ == 0;
        return isCap
                ? LapGain.atZero(band.lap)
                : LapGain.of(band.lap, Objects.requireNonNull(this.lapBlocks.get(band), band.lap),
                        onFace.x * alongZ - onFace.z * alongX);
    }

    private static Map<Band, Integer> lapBlocksOf(CuboidAtlas atlas) {
        Map<Band, Integer> edgeBlocks = new EnumMap<>(Band.class);
        for (CuboidFace face : atlas.faces()) {
            for (Band band : Band.values()) {
                if (band.componentOf(face.alongX()) != 0) {
                    edgeBlocks.put(band, face.widthBlocks());
                }

                if (band.componentOf(face.alongZ()) != 0) {
                    edgeBlocks.put(band, face.depthBlocks());
                }
            }
        }

        int edgeSumBlocks = 0;
        for (int edge : edgeBlocks.values()) {
            edgeSumBlocks += edge;
        }

        Map<Band, Integer> lapBlocks = new EnumMap<>(Band.class);
        for (Map.Entry<Band, Integer> edge : edgeBlocks.entrySet()) {
            lapBlocks.put(edge.getKey(), BAND_SIDES * (edgeSumBlocks - edge.getValue()));
        }

        return lapBlocks;
    }
}
