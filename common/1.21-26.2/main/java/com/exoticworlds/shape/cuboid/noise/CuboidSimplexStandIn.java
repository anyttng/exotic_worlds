package com.exoticworlds.shape.cuboid.noise;

import java.util.List;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.engine.noise.PerlinMath;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.cuboid.CuboidAskingFace;
import com.exoticworlds.engine.noise.cuboid.CuboidCrossings.Crossing;
import com.exoticworlds.engine.noise.cuboid.CuboidLattice;
import com.exoticworlds.engine.noise.cuboid.CuboidNoiseSampler;
import com.exoticworlds.engine.noise.cuboid.CuboidNoiseSampler.Part;
import com.exoticworlds.mixin.SimplexNoiseAccessor;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class CuboidSimplexStandIn implements SimplexField {
    static final double AMPLITUDE = 1.492;

    static final double RATE = 1.939;

    private static final int PERMUTATION_COUNT = 256;

    private static final double BETWEEN_PLANES = 0.5;

    private static final double PLANE = 0.0;

    private static final double NO_Y_SCALE = 0.0;

    private final List<CuboidFace> faces;

    private final CuboidAskingFace asking;

    private final CuboidLattice lattice;

    private CuboidSimplexStandIn(CuboidAtlas atlas, CuboidLattice lattice) {
        this.faces = atlas.faces();
        this.asking = CuboidAskingFace.of(atlas);
        this.lattice = lattice;
    }

    static CuboidSimplexStandIn of(CuboidAtlas atlas, double scale, SimplexNoise noise) {
        return of(atlas, scale, ((SimplexNoiseAccessor) (Object) noise).exotic_worlds$permutations());
    }

    static CuboidSimplexStandIn of(CuboidAtlas atlas, double scale, int[] permutations) {
        byte[] table = new byte[PERMUTATION_COUNT];
        for (int i = 0; i < table.length; i++) {
            table[i] = (byte) permutations[i];
        }

        return new CuboidSimplexStandIn(atlas,
                CuboidLattice.of(table, BETWEEN_PLANES, PerlinMath.NO_FUDGE, atlas, scale * RATE));
    }

    @Override
    public boolean canCarry() {
        return true;
    }

    @Override
    public double sample(SimplexNoise noise, double x, double z, boolean shouldUseNoiseStart) {
        return sample(x, z);
    }

    double sample(double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        int atlasFace = this.asking.faceAt(blockX, blockZ);
        if (atlasFace == CuboidAskingFace.NO_FACE) {
            Crossing crossing = this.asking.crossingOf(blockX, blockZ);
            return sampleOnFace(crossing.face(), this.asking.localX(crossing, x, z),
                    this.asking.localZ(crossing, x, z));
        }

        CuboidFace face = this.faces.get(atlasFace);
        return sampleOnFace(atlasFace, x - face.minBlockX(), z - face.minBlockZ());
    }

    double sampleOnFace(int atlasFace, double localX, double localZ) {
        return AMPLITUDE * CuboidNoiseSampler.sample(Part.VALUE, this.lattice, atlasFace, localX, PLANE, localZ,
                NO_Y_SCALE, NO_Y_SCALE);
    }
}
