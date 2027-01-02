package com.exoticworlds.shape.cuboid.noise;

import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.carried;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.cuboidFold;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.edgeBlocks;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.pointBy;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.feature.noise.NoiseOffsets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.CompiledDensity;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.exoticworlds.engine.noise.FoldedSamplers;
import com.exoticworlds.engine.noise.NoiseRouterFields;
import com.exoticworlds.engine.noise.NoiseScaleLadder;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

class CuboidDistanceToPointTest {
    private static final List<CuboidShape> SHAPES = List.of(
            new CuboidShape(16, 16, 16), new CuboidShape(16, 24, 40), new CuboidShape(3, 5, 2));

    private static final Vec3i POINT = Vec3i.ZERO;
    private static final int BLOCK_Y = 64;
    private static final int STRIDE_BLOCKS = 7;
    private static final int CORNER_CELL_BLOCKS = 1;
    private static final double CELL_CENTER = 0.5;
    private static final double TOLERANCE = 1.0E-3;

    private static DensitySampler distance(WorldFold fold, DistanceMetric metric) {
        return FoldedSamplers.distanceToPoint(
                new FoldedCompileContext(CompiledDensity.getNoiselessContext(), fold, LevelStem.END, List.of(),
                        new NoiseOffsets(), NoiseScaleLadder.NONE, NoiseRouterFields.NONE),
                POINT, metric);
    }

    private static float sample(DensitySampler distance, int blockX, int blockZ) {
        return distance.sampleValue(SamplerContext.EMPTY_UNCACHED, blockX, BLOCK_Y, blockZ);
    }

    private static CuboidFace faceOfThePoint(CuboidAtlas atlas) {
        return atlas.faces().stream()
                .filter(face -> face.contains(POINT.getX(), POINT.getZ()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void onThePointsFaceEveryMetricReadsTheRawDelta() {
        for (CuboidShape shape : SHAPES) {
            CuboidAtlas atlas = shape.atlas();
            CuboidFace face = faceOfThePoint(atlas);
            for (DistanceMetric metric : DistanceMetric.values()) {
                DensitySampler distance = distance(cuboidFold(atlas), metric);
                for (int localX = 0; localX < face.widthBlocks(); localX += STRIDE_BLOCKS) {
                    for (int localZ = 0; localZ < face.depthBlocks(); localZ += STRIDE_BLOCKS) {
                        int blockX = face.blockX(localX);
                        int blockZ = face.blockZ(localZ);
                        assertEquals(metric.compute(POINT.getX() - blockX, POINT.getY() - BLOCK_Y,
                                POINT.getZ() - blockZ), sample(distance, blockX, blockZ),
                                () -> metric + " at (" + blockX + ", " + blockZ + ") of " + shape);
                    }
                }
            }
        }
    }

    @Test
    void aBlockPastAnEdgeReadsAsItsCarriedTwin() {
        for (CuboidShape shape : SHAPES) {
            CuboidAtlas atlas = shape.atlas();
            for (DistanceMetric metric : DistanceMetric.values()) {
                DensitySampler distance = distance(cuboidFold(atlas), metric);
                for (CuboidEdge edge : atlas.edges()) {
                    CuboidFace first = CuboidFixtures.face(atlas, edge.first());
                    for (int along = CORNER_CELL_BLOCKS; along < edgeBlocks(first, edge.firstSide()) - CORNER_CELL_BLOCKS;
                            along += STRIDE_BLOCKS) {
                        double[] past = pointBy(first, edge.firstSide(), along + CELL_CENTER, CELL_CENTER);
                        double[] twin = carried(edge.transform(), past);
                        int where = along;
                        assertEquals(sample(distance, Mth.floor(twin[0]), Mth.floor(twin[1])),
                                sample(distance, Mth.floor(past[0]), Mth.floor(past[1])),
                                () -> metric + " past " + edge.first() + " " + edge.firstSide() + " at " + where
                                        + " blocks along, " + shape);
                    }
                }
            }
        }
    }

    @Test
    void theEuclideanDistanceIsTheFoldsOwn() {
        for (CuboidShape shape : SHAPES) {
            CuboidAtlas atlas = shape.atlas();
            WorldFold fold = cuboidFold(atlas);
            DensitySampler distance = distance(fold, DistanceMetric.EUCLIDEAN);
            for (CuboidFace face : atlas.faces()) {
                for (int localX = 0; localX < face.widthBlocks(); localX += STRIDE_BLOCKS) {
                    for (int localZ = 0; localZ < face.depthBlocks(); localZ += STRIDE_BLOCKS) {
                        int blockX = face.blockX(localX);
                        int blockZ = face.blockZ(localZ);
                        double expected = Math.sqrt(fold.sqrDistanceBlocks(blockX + CELL_CENTER, BLOCK_Y,
                                blockZ + CELL_CENTER, POINT.getX() + CELL_CENTER, POINT.getY(),
                                POINT.getZ() + CELL_CENTER));
                        assertEquals(expected, sample(distance, blockX, blockZ), TOLERANCE * (1.0 + expected),
                                () -> "at (" + blockX + ", " + blockZ + ") on " + face.side() + " of " + shape);
                    }
                }
            }
        }
    }
}
