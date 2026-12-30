package com.exoticworlds.engine.noise.cuboid;

import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.MIN_CHUNK_X;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.MIN_CHUNK_Z;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.acrossBlocks;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.atlases;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.carried;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.edgeBlocks;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.pointBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidEdge;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.core.fold.cuboid.CuboidFace.BoxVector;
import com.exoticworlds.core.fold.cuboid.CuboidFixtures;
import com.exoticworlds.core.fold.cuboid.CuboidVertex;
import com.exoticworlds.engine.noise.BoxDivisors;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.PerlinMath;
import com.exoticworlds.engine.noise.cuboid.CuboidNoiseSampler.Part;
import com.exoticworlds.shape.cuboid.noise.CuboidOctaves;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

class CuboidNoiseSamplerTest {
    private static final long SEED = 0x0153EL;
    private static final int SAMPLES = 64;
    private static final int ARC_STEPS = 200;
    private static final double ARC_RADIUS_CELLS = 0.3;
    private static final double QUARTER = Math.PI / 2.0;
    private static final double SAME_VALUE = 1.0E-5;
    private static final double SAME_POINT = 1.0E-9;
    private static final double SLOPE_STEP_CELLS = 1.0E-3;
    private static final double SLOPE_TOLERANCE = 1.0E-4;
    private static final double LARGEST_ARC_STEP = 0.02;
    private static final double MIN_SPREAD = 0.1;
    private static final double HEIGHT_SPAN = 8.0;
    private static final double NO_Y_SCALE = 0.0;
    private static final double COMPILED_SCALE = 0.25;
    private static final double DIVISOR = 4.0;
    private static final int FIRST_OCTAVE = -3;

    private static final BoxDivisors UNEQUAL_DIVISORS = new BoxDivisors(16.0, 24.0, 8.0);

    private static final double[] SCALES = {0.01, 0.0625, 0.25, 1.17};

    private static final double[] Y_SCALES = {NO_Y_SCALE, 1.0};

    private record Field(CuboidAtlas atlas, CuboidLattice lattice, double scale, double yScale) {
        static List<Field> all() {
            List<Field> fields = new ArrayList<>();
            for (CuboidAtlas atlas : atlases()) {
                for (double scale : SCALES) {
                    for (double yScale : Y_SCALES) {
                        fields.add(of(atlas, scale, yScale));
                    }
                }
            }

            return fields;
        }

        static Field of(CuboidAtlas atlas, double scale, double yScale) {
            ImprovedNoise noise = new ImprovedNoise(new LegacyRandomSource(SEED));
            return new Field(atlas, CuboidLattice.of(noise.p, noise.yo, PerlinMath.NO_FUDGE, atlas, scale), scale,
                    yScale);
        }

        CuboidFace face(CuboidFace.Side side) {
            return CuboidFixtures.face(this.atlas, side);
        }

        double cellBlocks(int blocks) {
            return (double) blocks / CuboidLattice.cellsAlong(blocks, this.scale);
        }

        double valueAtFlat(CuboidFace face, double[] flat, double y) {
            return value(face, flat[0] - face.minBlockX(), flat[1] - face.minBlockZ(), y);
        }

        double value(CuboidFace face, double localX, double localZ, double y) {
            assertTrue(localX > -SAME_POINT && localX < face.widthBlocks() + SAME_POINT, "x " + localX);
            assertTrue(localZ > -SAME_POINT && localZ < face.depthBlocks() + SAME_POINT, "z " + localZ);
            return CuboidNoiseSampler.sample(Part.VALUE, this.lattice, this.atlas.faces().indexOf(face), localX, y,
                    localZ, this.yScale, y);
        }
    }

    private static NormalNoise normalNoise() {
        return NormalNoise.create(new LegacyRandomSource(SEED), FIRST_OCTAVE, 1.0, 1.0);
    }

    @Test
    void valueAgreesOnBothFacesOfEveryEdge() {
        Random random = new Random(SEED);
        for (Field field : Field.all()) {
            for (CuboidEdge edge : field.atlas().edges()) {
                CuboidFace first = field.face(edge.first());
                CuboidFace second = field.face(edge.second());
                for (int i = 0; i < SAMPLES; i++) {
                    double[] onEdge = pointBy(first, edge.firstSide(),
                            random.nextDouble() * edgeBlocks(first, edge.firstSide()), 0.0);
                    double y = random.nextDouble() * HEIGHT_SPAN;
                    assertEquals(field.valueAtFlat(first, onEdge, y),
                            field.valueAtFlat(second, carried(edge.transform(), onEdge), y), SAME_VALUE,
                            edge.first() + " to " + edge.second());
                }
            }
        }
    }

    @Test
    void dividedOctavesAgreeOnBothFacesOfEveryEdge() {
        Random random = new Random(SEED);
        NormalNoise noise = normalNoise();
        for (CuboidAtlas atlas : atlases()) {
            CuboidOctaves octaves = CuboidOctaves.compile(atlas, COMPILED_SCALE, UNEQUAL_DIVISORS, noise);
            for (CuboidEdge edge : atlas.edges()) {
                CuboidFace first = CuboidFixtures.face(atlas, edge.first());
                CuboidFace second = CuboidFixtures.face(atlas, edge.second());
                for (int i = 0; i < SAMPLES; i++) {
                    double[] onEdge = pointBy(first, edge.firstSide(),
                            random.nextDouble() * edgeBlocks(first, edge.firstSide()), 0.0);
                    double[] carried = carried(edge.transform(), onEdge);
                    double y = random.nextDouble() * HEIGHT_SPAN;
                    assertEquals(
                            octaves.sampleOnFace(atlas.faces().indexOf(first), onEdge[0] - first.minBlockX(), y,
                                    onEdge[1] - first.minBlockZ()),
                            octaves.sampleOnFace(atlas.faces().indexOf(second), carried[0] - second.minBlockX(), y,
                                    carried[1] - second.minBlockZ()),
                            SAME_VALUE, edge.first() + " to " + edge.second());
                }
            }
        }
    }

    @Test
    void aDivisorThinsTheCellsOfItsOwnBoxAxisAlone() {
        CuboidAtlas atlas = CuboidAtlas.of(16, 24, 40, MIN_CHUNK_X, MIN_CHUNK_Z);
        ImprovedNoise noise = new ImprovedNoise(new LegacyRandomSource(SEED));
        CuboidLattice whole = CuboidLattice.of(noise.p, noise.yo, PerlinMath.NO_FUDGE, atlas, COMPILED_SCALE);
        CuboidLattice divided = CuboidLattice.of(noise.p, noise.yo, PerlinMath.NO_FUDGE, atlas, COMPILED_SCALE,
                new BoxDivisors(DIVISOR, 1.0, 1.0));
        int front = atlas.faces().indexOf(CuboidFixtures.face(atlas, CuboidFace.Side.FRONT));
        assertEquals(whole.faces()[front].xCells() / (int) DIVISOR, divided.faces()[front].xCells());
        assertEquals(whole.faces()[front].zCells(), divided.faces()[front].zCells());
    }

    @Test
    void slopeAgreesAcrossEveryEdge() {
        Random random = new Random(SEED);
        for (Field field : Field.all()) {
            for (CuboidEdge edge : field.atlas().edges()) {
                CuboidFace first = field.face(edge.first());
                CuboidFace second = field.face(edge.second());
                double step = SLOPE_STEP_CELLS * Math.min(
                        field.cellBlocks(acrossBlocks(first, edge.firstSide())),
                        field.cellBlocks(acrossBlocks(second, edge.secondSide())));
                for (int i = 0; i < SAMPLES; i++) {
                    double along = random.nextDouble() * edgeBlocks(first, edge.firstSide());
                    double y = random.nextDouble() * HEIGHT_SPAN;
                    double onEdge = field.valueAtFlat(first, pointBy(first, edge.firstSide(), along, 0.0), y);
                    double before = field.valueAtFlat(first, pointBy(first, edge.firstSide(), along, -step), y);
                    double after = field.valueAtFlat(second,
                            carried(edge.transform(), pointBy(first, edge.firstSide(), along, step)), y);
                    assertEquals((onEdge - before) / SLOPE_STEP_CELLS, (after - onEdge) / SLOPE_STEP_CELLS,
                            SLOPE_TOLERANCE / SLOPE_STEP_CELLS, edge.first() + " to " + edge.second());
                }
            }
        }
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record ArcEnd(double[] boxPoint, double value) {
        boolean meets(ArcEnd other) {
            return Math.abs(this.boxPoint[0] - other.boxPoint[0]) < SAME_POINT
                    && Math.abs(this.boxPoint[1] - other.boxPoint[1]) < SAME_POINT
                    && Math.abs(this.boxPoint[2] - other.boxPoint[2]) < SAME_POINT;
        }
    }

    @Test
    void fieldIsContinuousAroundEveryVertex() {
        for (Field field : Field.all()) {
            for (CuboidVertex vertex : field.atlas().vertices()) {
                List<ArcEnd> ends = new ArrayList<>();
                for (CuboidFace.Side side : vertex.faces()) {
                    walkArc(field, field.face(side), vertex.point(), ends);
                }

                assertEquals(6, ends.size());
                for (ArcEnd end : ends) {
                    List<ArcEnd> met = ends.stream().filter(other -> other != end && other.meets(end)).toList();
                    assertEquals(1, met.size(), "arc ends meeting at one point of vertex " + vertex.point());
                    assertEquals(end.value(), met.getFirst().value(), SAME_VALUE, "vertex " + vertex.point());
                }
            }
        }
    }

    private static void walkArc(Field field, CuboidFace face, BoxVector vertex, List<ArcEnd> ends) {
        int cornerX = face.boxPoint(0, 0).equals(vertex) || face.boxPoint(0, face.depthBlocks()).equals(vertex)
                ? 0
                : face.widthBlocks();
        int cornerZ = face.boxPoint(cornerX, 0).equals(vertex) ? 0 : face.depthBlocks();
        assertEquals(vertex, face.boxPoint(cornerX, cornerZ));
        double radiusX = (cornerX == 0 ? 1 : -1) * ARC_RADIUS_CELLS * field.cellBlocks(face.widthBlocks());
        double radiusZ = (cornerZ == 0 ? 1 : -1) * ARC_RADIUS_CELLS * field.cellBlocks(face.depthBlocks());
        double previous = Double.NaN;
        for (int step = 0; step <= ARC_STEPS; step++) {
            double angle = QUARTER * step / ARC_STEPS;
            double localX = cornerX + radiusX * Math.cos(angle);
            double localZ = cornerZ + radiusZ * Math.sin(angle);
            double value = field.value(face, localX, localZ, 0.37);
            if (step == 0 || step == ARC_STEPS) {
                ends.add(new ArcEnd(boxPoint(face, localX, localZ), value));
            }

            if (step > 0) {
                assertTrue(Math.abs(value - previous) < LARGEST_ARC_STEP,
                        "step " + Math.abs(value - previous) + " on " + face.side() + " at vertex " + vertex);
            }

            previous = value;
        }
    }

    private static double[] boxPoint(CuboidFace face, double localX, double localZ) {
        return new double[] {
                face.origin().a() + localX * face.alongX().a() + localZ * face.alongZ().a(),
                face.origin().b() + localX * face.alongX().b() + localZ * face.alongZ().b(),
                face.origin().c() + localX * face.alongX().c() + localZ * face.alongZ().c()};
    }

    @Test
    void compiledOctavesSumTheFaceLattices() {
        CuboidAtlas atlas = CuboidAtlas.of(3, 5, 2, MIN_CHUNK_X, MIN_CHUNK_Z);
        NormalNoise noise = normalNoise();
        CuboidOctaves octaves = CuboidOctaves.compile(atlas, COMPILED_SCALE, BoxDivisors.UNDIVIDED, noise);
        Random random = new Random(SEED);
        for (CuboidFace face : atlas.faces()) {
            for (int i = 0; i < SAMPLES; i++) {
                int localX = random.nextInt(face.widthBlocks());
                int localZ = random.nextInt(face.depthBlocks());
                double y = random.nextDouble() * HEIGHT_SPAN;
                double halves = layerSum(atlas, noise.first, 1.0, face, localX, localZ, y, false)
                        + layerSum(atlas, noise.second, NoiseConstants.SECOND_LAYER_DETUNE, face, localX, localZ, y,
                                false);
                assertEquals(halves * noise.valueFactor,octaves.sample(face.blockX(localX), y, face.blockZ(localZ)), SAME_VALUE);
            }
        }
    }

    @Test
    void aSampleAtTheNoiseOriginTakesEveryOctaveAtItsOwnOriginHeight() {
        CuboidAtlas atlas = CuboidAtlas.of(3, 5, 2, MIN_CHUNK_X, MIN_CHUNK_Z);
        PerlinNoise noise = normalNoise().first;
        CuboidOctaves octaves = CuboidOctaves.compile(atlas, COMPILED_SCALE, BoxDivisors.UNDIVIDED, noise);
        Random random = new Random(SEED);
        for (CuboidFace face : atlas.faces()) {
            for (int i = 0; i < SAMPLES; i++) {
                int localX = random.nextInt(face.widthBlocks());
                int localZ = random.nextInt(face.depthBlocks());
                double y = random.nextDouble() * HEIGHT_SPAN;
                assertEquals(layerSum(atlas, noise, 1.0, face, localX, localZ, y, true),
                        octaves.sample(face.blockX(localX), y, face.blockZ(localZ), NO_Y_SCALE, NO_Y_SCALE, true),
                        SAME_VALUE);
            }
        }
    }

    private static double layerSum(CuboidAtlas atlas, PerlinNoise half, double detune, CuboidFace face, int localX,
            int localZ, double y, boolean shouldUseNoiseOrigin) {
        int octaves = half.amplitudes.size();
        double sum = 0.0;
        for (int i = 0; i < octaves; i++) {
            ImprovedNoise leaf = half.getOctaveNoise(octaves - 1 - i);
            if (leaf == null) {
                continue;
            }

            double frequency = half.lowestFreqInputFactor * Math.pow(2.0, i) * detune;
            double amplitude = half.amplitudes.getDouble(i) * half.lowestFreqValueFactor / Math.pow(2.0, i);
            CuboidLattice lattice = CuboidLattice.of(leaf.p, leaf.yo, PerlinMath.NO_FUDGE, atlas,
                    COMPILED_SCALE * frequency);
            double octaveY = shouldUseNoiseOrigin ? -leaf.yo : PerlinNoise.wrap(y * frequency);
            sum += amplitude * CuboidNoiseSampler.sample(Part.VALUE, lattice, atlas.faces().indexOf(face), localX,
                    octaveY, localZ, NO_Y_SCALE, NO_Y_SCALE);
        }

        return sum;
    }

    @Test
    void blockOutsideEveryFaceIsRefused() {
        CuboidAtlas atlas = CuboidAtlas.of(3, 5, 2, MIN_CHUNK_X, MIN_CHUNK_Z);
        CuboidOctaves octaves = CuboidOctaves.compile(atlas, COMPILED_SCALE, BoxDivisors.UNDIVIDED, normalNoise());
        CuboidFace top = CuboidFixtures.face(atlas, CuboidFace.Side.TOP);
        assertThrows(IllegalArgumentException.class,
                () -> octaves.sample(top.blockX(top.widthBlocks()), 0.0, top.blockZ(0)));
    }

    @Test
    void fieldVariesOnEveryFace() {
        Random random = new Random(SEED);
        CuboidAtlas atlas = CuboidAtlas.of(16, 24, 40, MIN_CHUNK_X, MIN_CHUNK_Z);
        Field field = Field.of(atlas, 0.25, NO_Y_SCALE);
        for (CuboidFace face : atlas.faces()) {
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            for (int i = 0; i < SAMPLES; i++) {
                double value = field.value(face, random.nextDouble() * face.widthBlocks(),
                        random.nextDouble() * face.depthBlocks(), 0.37);
                min = Math.min(min, value);
                max = Math.max(max, value);
            }

            assertTrue(max - min > MIN_SPREAD, "spread " + (max - min) + " on " + face.side());
        }
    }
}
