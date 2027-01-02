package com.exoticworlds.scan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.sun.management.ThreadMXBean;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

class LatticeHotPathScan {
    private static final Path REPORT = Path.of(System.getProperty("toroidal.reports", "build/reports"))
            .resolve("scan").resolve("lattice-hot-paths.txt");

    private static final int WARM_UP_CALLS = 300_000;
    private static final int MEASURED_CALLS = 2_000_000;

    private static final int POINTS = 16;
    private static final double SPREAD_BLOCKS = 8.0;
    private static final double SEAM_INSET_BLOCKS = 3.5;
    private static final double LAP_OVERSHOOT_BLOCKS = 5.5;
    private static final double FLOOR_Y = 64.0;
    private static final int SECTION_Y = 4;
    private static final int HASH_FACTOR = 31;
    private static final double BOX_RADIUS_BLOCKS = 0.5;
    private static final int CUBOID_EDGE_CHUNKS = 32;
    private static final String CUBOID_NAME = "cuboid";

    private static final String ROW_FORMAT =
            "path=%s world=%s fold=%s case=%s bytes_per_call=%.1f ns_per_call=%.1f checksum=%d";

    private static final List<World> WORLDS = List.of(
            new World("square_skew4", ShapeFixtures.loopedBounds(-16, 16, -16, 16), 4),
            new World("uneven_skew5", ShapeFixtures.loopedBounds(-24, 8, -10, 6), 5));

    @Test
    void measureTheHotPaths() {
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        List<String> rows = new ArrayList<>();
        for (World world : WORLDS) {
            List<Named> folds = List.of(
                    new Named("per_axis", WorldFolds.of(ShapeFixtures.torus(world.bounds()))),
                    new Named("skewed", WorldFolds.of(FlatShape.latticeTorus(world.bounds(), world.skewChunks()))));
            for (Inputs inputs : List.of(Inputs.sameHalf(world), Inputs.acrossTheSeam(world))) {
                for (Named named : folds) {
                    rows.addAll(rows(threads, world.name(), named, inputs));
                }
            }
        }

        CuboidAtlas atlas = CuboidAtlas.of(CUBOID_EDGE_CHUNKS, CUBOID_EDGE_CHUNKS, CUBOID_EDGE_CHUNKS,
                CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);
        Named cuboid = new Named(CUBOID_NAME, CuboidFixtures.cuboidFold(atlas));
        for (Inputs inputs : List.of(Inputs.sameFace(atlas), Inputs.acrossTheEdge(atlas))) {
            rows.addAll(rows(threads, CUBOID_NAME, cuboid, inputs));
        }

        write(rows);
    }

    private static List<String> rows(ThreadMXBean threads, String world, Named named, Inputs in) {
        List<String> rows = new ArrayList<>();
        for (MeasuredPath path : paths(named.fold(), in)) {
            rows.add(row(threads, path.name(), world, named, in, path.hotPath()));
        }

        return rows;
    }

    private static List<MeasuredPath> paths(WorldFold fold, Inputs in) {
        return List.of(
                new MeasuredPath("fold_vec3",
                        index -> xz(fold.fold(in.foldPoints[index]))),
                new MeasuredPath("fold_block",
                        index -> xz(fold.fold(in.foldBlocks[index]))),
                new MeasuredPath("fold_chunk",
                        index -> xz(fold.fold(in.foldChunks[index]))),
                new MeasuredPath("fold_section",
                        index -> xz(fold.fold(in.foldSections[index]))),
                new MeasuredPath("fold_block_node",
                        index -> Long.hashCode(fold.foldBlockNode(in.blockNodes[index]))),
                new MeasuredPath("fold_chunk_key",
                        index -> Long.hashCode(fold.foldChunkKey(in.chunkKeys[index]))),
                new MeasuredPath("fold_section_node",
                        index -> Long.hashCode(fold.foldSectionNode(in.sectionNodes[index]))),
                new MeasuredPath("fold_oriented_vec3",
                        index -> xz(fold.foldOriented(in.foldPoints[index]))),
                new MeasuredPath("fold_oriented_block",
                        index -> blockXz(fold.foldOriented(in.foldBlocks[index]))),
                new MeasuredPath("fold_oriented_chunk",
                        index -> chunkXz(fold.foldOriented(in.foldChunks[index]))),
                new MeasuredPath("fold_transformation",
                        index -> shift(fold.foldTransformation(in.foldPoints[index]))),
                new MeasuredPath("nearest_copy_vec3",
                        index -> xz(fold.nearestCopy(in.refs[index], in.targets[index]))),
                new MeasuredPath("nearest_copy_block",
                        index -> xz(fold.nearestCopy(in.refBlocks[index], in.targetBlocks[index]))),
                new MeasuredPath("nearest_copy_chunk",
                        index -> xz(fold.nearestCopy(in.refChunks[index], in.targetChunks[index]))),
                new MeasuredPath("nearest_copy_chunk_key",
                        index -> Long.hashCode(fold.nearestCopyChunkKey(in.refKeys[index], in.targetKeys[index]))),
                new MeasuredPath("nearest_copy_oriented_vec3",
                        index -> xz(fold.nearestCopyOriented(in.refs[index], in.targets[index]))),
                new MeasuredPath("nearest_copy_oriented_block",
                        index -> blockXz(fold.nearestCopyOriented(in.refBlocks[index], in.targetBlocks[index]))),
                new MeasuredPath("nearest_copy_oriented_box",
                        index -> boxXz(fold.nearestCopyOriented(in.refs[index], in.targetBoxes[index]))),
                new MeasuredPath("nearest_transformation_vec3",
                        index -> shift(fold.nearestCopyTransformation(in.refs[index], in.targets[index]))),
                new MeasuredPath("nearest_transformation_block",
                        index -> shift(fold.nearestCopyTransformation(in.refBlocks[index], in.targetBlocks[index]))),
                new MeasuredPath("nearest_transformation_chunk",
                        index -> shift(fold.nearestCopyTransformation(in.refChunks[index], in.targetChunks[index]))),
                new MeasuredPath("sqr_distance",
                        index -> (int) fold.sqrDistanceBlocks(in.refs[index].x, in.refs[index].y, in.refs[index].z,
                                in.targets[index].x, in.targets[index].y, in.targets[index].z)),
                new MeasuredPath("sqr_chunk_distance",
                        index -> fold.sqrDistanceChunks(in.refChunks[index], in.targetChunks[index])));
    }

    private static int hash(int x, int z) {
        return x * HASH_FACTOR + z;
    }

    private static int turn(FoldOrientation orientation) {
        return (orientation.isSwappingAxes() ? 4 : 0) + (orientation.isXFlipped() ? 2 : 0)
                + (orientation.isZFlipped() ? 1 : 0);
    }

    private static int xz(Vec3 pos) {
        return hash((int) pos.x, (int) pos.z);
    }

    private static int xz(BlockPos pos) {
        return hash(pos.getX(), pos.getZ());
    }

    private static int xz(ChunkPos pos) {
        return hash(ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
    }

    private static int xz(SectionPos pos) {
        return hash(pos.x(), pos.z());
    }

    private static int xz(WorldFold.Folded<Vec3> folded) {
        return xz(folded.value()) * HASH_FACTOR + turn(folded.orientation());
    }

    private static int blockXz(WorldFold.Folded<BlockPos> folded) {
        return xz(folded.value()) * HASH_FACTOR + turn(folded.orientation());
    }

    private static int chunkXz(WorldFold.Folded<ChunkPos> folded) {
        return xz(folded.value()) * HASH_FACTOR + turn(folded.orientation());
    }

    private static int boxXz(WorldFold.Folded<AABB> folded) {
        AABB box = folded.value();
        return hash((int) box.minX, (int) box.minZ) * HASH_FACTOR + turn(folded.orientation());
    }

    private static int shift(DeckTransformation move) {
        return hash(move.blockTransform().xShift(), move.blockTransform().zShift()) * HASH_FACTOR
                + turn(move.getOrientation());
    }

    private static String row(ThreadMXBean threads, String path, String world, Named named, Inputs inputs,
            HotPath hotPath) {
        int total = 0;
        for (int index = 0; index < WARM_UP_CALLS; index++) {
            total += hotPath.call(index % POINTS);
        }

        long bytesBefore = threads.getCurrentThreadAllocatedBytes();
        long started = System.nanoTime();
        for (int index = 0; index < MEASURED_CALLS; index++) {
            total += hotPath.call(index % POINTS);
        }

        long elapsed = System.nanoTime() - started;
        long bytes = threads.getCurrentThreadAllocatedBytes() - bytesBefore;
        return String.format(Locale.ROOT, ROW_FORMAT, path, world, named.name(), inputs.name(),
                (double) bytes / MEASURED_CALLS, (double) elapsed / MEASURED_CALLS, total);
    }

    private static void write(List<String> rows) {
        try {
            Files.createDirectories(REPORT.getParent());
            Files.write(REPORT, rows);
        } catch (IOException failed) {
            throw new UncheckedIOException(failed);
        }
    }

    @FunctionalInterface
    private interface HotPath {
        int call(int index);
    }

    private record MeasuredPath(String name, HotPath hotPath) {
    }

    private record Named(String name, WorldFold fold) {
    }

    private record World(String name, WorldLoopBounds bounds, int skewChunks) {
        WorldLoopBounds.AxisBounds.Looped xAxis() {
            return (WorldLoopBounds.AxisBounds.Looped) this.bounds.x();
        }

        WorldLoopBounds.AxisBounds.Looped zAxis() {
            return (WorldLoopBounds.AxisBounds.Looped) this.bounds.z();
        }
    }

    private static final class Inputs {
        private final String name;
        private final Vec3[] refs = new Vec3[POINTS];
        private final Vec3[] targets = new Vec3[POINTS];
        private final Vec3[] foldPoints = new Vec3[POINTS];
        private final BlockPos[] refBlocks = new BlockPos[POINTS];
        private final BlockPos[] targetBlocks = new BlockPos[POINTS];
        private final ChunkPos[] refChunks = new ChunkPos[POINTS];
        private final ChunkPos[] targetChunks = new ChunkPos[POINTS];
        private final long[] chunkKeys = new long[POINTS];
        private final long[] blockNodes = new long[POINTS];
        private final long[] sectionNodes = new long[POINTS];
        private final long[] refKeys = new long[POINTS];
        private final long[] targetKeys = new long[POINTS];
        private final BlockPos[] foldBlocks = new BlockPos[POINTS];
        private final ChunkPos[] foldChunks = new ChunkPos[POINTS];
        private final SectionPos[] foldSections = new SectionPos[POINTS];
        private final AABB[] targetBoxes = new AABB[POINTS];

        private Inputs(String name) {
            this.name = name;
        }

        String name() {
            return this.name;
        }

        static Inputs sameHalf(World world) {
            Inputs inputs = new Inputs("same_half");
            double centerX = (world.xAxis().getMinBlock() + world.xAxis().getMaxBlock()) / 2.0;
            double centerZ = (world.zAxis().getMinBlock() + world.zAxis().getMaxBlock()) / 2.0;
            for (int index = 0; index < POINTS; index++) {
                double offset = spread(index);
                inputs.fill(index, new Vec3(centerX + 0.5, FLOOR_Y, centerZ + 0.5),
                        new Vec3(centerX + offset, FLOOR_Y, centerZ - offset), new Vec3(centerX - offset, FLOOR_Y,
                                centerZ + offset));
            }

            return inputs;
        }

        static Inputs acrossTheSeam(World world) {
            Inputs inputs = new Inputs("across_the_seam");
            WorldLoopBounds.AxisBounds.Looped x = world.xAxis();
            WorldLoopBounds.AxisBounds.Looped z = world.zAxis();
            double centerZ = (z.getMinBlock() + z.getMaxBlock()) / 2.0;
            for (int index = 0; index < POINTS; index++) {
                double offset = spread(index);
                Vec3 lapOutside = (index & 1) == 0
                        ? new Vec3(x.getMaxBlock() + LAP_OVERSHOOT_BLOCKS + offset, FLOOR_Y, centerZ + offset)
                        : new Vec3(x.getMinBlock() + x.getWidthChunks() * CoordinateConstants.CHUNK_WIDTH_BLOCKS / 2.0 + offset, FLOOR_Y,
                                z.getMaxBlock() + LAP_OVERSHOOT_BLOCKS + offset);
                inputs.fill(index, new Vec3(x.getMaxBlock() - SEAM_INSET_BLOCKS, FLOOR_Y, centerZ + offset),
                        new Vec3(x.getMinBlock() + SEAM_INSET_BLOCKS + Math.abs(offset), FLOOR_Y, centerZ - offset),
                        lapOutside);
            }

            return inputs;
        }

        static Inputs sameFace(CuboidAtlas atlas) {
            Inputs inputs = new Inputs("same_face");
            CuboidFace face = CuboidFixtures.face(atlas, CuboidFace.Side.FRONT);
            double centerX = face.minBlockX() + face.widthBlocks() / 2.0;
            double centerZ = face.minBlockZ() + face.depthBlocks() / 2.0;
            for (int index = 0; index < POINTS; index++) {
                double offset = spread(index);
                inputs.fill(index, new Vec3(centerX + 0.5, FLOOR_Y, centerZ + 0.5),
                        new Vec3(centerX + offset, FLOOR_Y, centerZ - offset),
                        new Vec3(centerX - offset, FLOOR_Y, centerZ + offset));
            }

            return inputs;
        }

        static Inputs acrossTheEdge(CuboidAtlas atlas) {
            Inputs inputs = new Inputs("across_the_edge");
            WorldFold fold = CuboidFixtures.cuboidFold(atlas);
            CuboidFace top = CuboidFixtures.face(atlas, CuboidFace.Side.TOP);
            for (int index = 0; index < POINTS; index++) {
                Direction side = (index & 1) == 0 ? Direction.WEST : Direction.EAST;
                double along = CuboidFixtures.edgeBlocks(top, side) / 4.0 + spread(index);
                double outward = LAP_OVERSHOOT_BLOCKS + Math.abs(spread(index));
                Vec3 inside = at(CuboidFixtures.pointBy(top, side, along, -SEAM_INSET_BLOCKS));
                Vec3 outside = at(CuboidFixtures.pointBy(top, side, along, outward));
                inputs.fill(index, inside, fold.fold(outside), outside);
            }

            return inputs;
        }

        private static Vec3 at(double[] flat) {
            return new Vec3(flat[0], FLOOR_Y, flat[1]);
        }

        private static double spread(int index) {
            return (index - POINTS / 2.0) / POINTS * SPREAD_BLOCKS;
        }

        private void fill(int index, Vec3 ref, Vec3 target, Vec3 folded) {
            this.refs[index] = ref;
            this.targets[index] = target;
            this.foldPoints[index] = folded;
            this.refBlocks[index] = BlockPos.containing(ref);
            this.targetBlocks[index] = BlockPos.containing(target);
            this.refChunks[index] = ChunkPositions.containing(this.refBlocks[index]);
            this.targetChunks[index] = ChunkPositions.containing(this.targetBlocks[index]);
            this.foldBlocks[index] = BlockPos.containing(folded);
            this.foldChunks[index] = ChunkPositions.containing(this.foldBlocks[index]);
            this.foldSections[index] = SectionPos.of(ChunkPositions.getX(this.foldChunks[index]), SECTION_Y,
                    ChunkPositions.getZ(this.foldChunks[index]));
            this.chunkKeys[index] = ChunkPositions.pack(this.foldChunks[index]);
            this.blockNodes[index] = this.foldBlocks[index].asLong();
            this.sectionNodes[index] = this.foldSections[index].asLong();
            this.refKeys[index] = ChunkPositions.pack(this.refChunks[index]);
            this.targetKeys[index] = ChunkPositions.pack(this.targetChunks[index]);
            this.targetBoxes[index] = new AABB(target.x - BOX_RADIUS_BLOCKS, target.y, target.z - BOX_RADIUS_BLOCKS,
                    target.x + BOX_RADIUS_BLOCKS, target.y + 1.0, target.z + BOX_RADIUS_BLOCKS);
        }
    }
}
