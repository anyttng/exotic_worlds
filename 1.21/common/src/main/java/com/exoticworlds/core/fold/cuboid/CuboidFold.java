package com.exoticworlds.core.fold.cuboid;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.AxisExtent;
import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldSlot;
import com.exoticworlds.core.fold.SeamBoxes;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.world.WorldLoopBounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CuboidFold implements WorldFold {
    static final int WEST = 0;
    static final int EAST = 1;
    static final int NORTH = 2;
    static final int SOUTH = 3;
    static final int SIDES = 4;
    private static final int NO_BAND = -1;
    static final int NO_FACE = -1;
    static final double NOT_PAST = -1.0;
    private static final double CELL_CENTER = 0.5;
    private static final int CHUNK_CENTER = CoordinateConstants.CHUNK_WIDTH_BLOCKS / 2;
    private static final int LAST_LOCAL_BLOCK = CoordinateConstants.CHUNK_WIDTH_BLOCKS - 1;
    private static final int CHUNK_CORNERS = 4;

    record Crossing(int face, int entrySide, SeamTransform transform) {
    }

    record Rect(int minX, int minZ, int endX, int endZ) {
        static Rect of(CuboidFace face) {
            return new Rect(
                    face.minBlockX(),
                    face.minBlockZ(),
                    face.minBlockX() + face.widthBlocks(),
                    face.minBlockZ() + face.depthBlocks());
        }

        int smallestEdgeChunks() {
            return Math.min(this.endX - this.minX, this.endZ - this.minZ) / CoordinateConstants.CHUNK_WIDTH_BLOCKS;
        }

        boolean contains(int blockX, int blockZ) {
            return blockX >= this.minX && blockX < this.endX && blockZ >= this.minZ && blockZ < this.endZ;
        }

        double bandDistance(int side, double x, double z, int blockX, int blockZ) {
            boolean alongZ = side == WEST || side == EAST;
            boolean inSpan = alongZ
                    ? blockZ >= this.minZ && blockZ < this.endZ
                    : blockX >= this.minX && blockX < this.endX;
            if (!inSpan) {
                return NOT_PAST;
            }

            return switch (side) {
                case WEST -> blockX < this.minX ? this.minX - x : NOT_PAST;
                case EAST -> blockX >= this.endX ? x - this.endX : NOT_PAST;
                case NORTH -> blockZ < this.minZ ? this.minZ - z : NOT_PAST;
                default -> blockZ >= this.endZ ? z - this.endZ : NOT_PAST;
            };
        }

        int chunkOvershoot(int chunkX, int chunkZ) {
            int pastX = Math.max(chunksPast(this.minX, this.endX, chunkX), 0);
            int pastZ = Math.max(chunksPast(this.minZ, this.endZ, chunkZ), 0);
            return Math.max(pastX, pastZ);
        }

        private static int chunksPast(int min, int end, int chunk) {
            int minChunk = SectionPos.blockToSectionCoord(min);
            int lastChunk = SectionPos.blockToSectionCoord(end) - 1;
            return Math.max(minChunk - chunk, chunk - lastChunk);
        }
    }

    private final CuboidAtlas atlas;

    private final ShapeOptions options;

    private final FoldSlot slot = new FoldSlot();

    private final Rect[] faces;

    private final Crossing[][] crossings;

    private final CuboidUnfoldings unfoldings;

    private final CuboidRegions regions;

    private final int smallestEdgeChunks;

    private final int maxViewDistanceChunks;

    private final int netSideBlocks;

    private final AxisExtent extentX;

    private final AxisExtent extentZ;

    public CuboidFold(CuboidAtlas atlas, ShapeOptions options) {
        this.atlas = atlas;
        this.options = options;
        List<CuboidFace> atlasFaces = atlas.faces();
        this.faces = new Rect[atlasFaces.size()];
        int smallestEdge = Integer.MAX_VALUE;
        for (int face = 0; face < this.faces.length; face++) {
            this.faces[face] = Rect.of(atlasFaces.get(face));
            smallestEdge = Math.min(smallestEdge, this.faces[face].smallestEdgeChunks());
        }

        this.crossings = crossingsOf(atlasFaces, atlas.edges());
        this.unfoldings = CuboidUnfoldings.of(this.faces, this.crossings);
        this.regions = new CuboidRegions(this.faces, this.crossings);
        this.smallestEdgeChunks = smallestEdge;
        this.maxViewDistanceChunks = Math.max(1, smallestEdge / 2 - CoordinateConstants.VIEW_DISTANCE_MARGIN_CHUNKS);
        this.netSideBlocks = netSideBlocks(this.faces);
        this.extentX = extentOf(this.faces, Direction.Axis.X);
        this.extentZ = extentOf(this.faces, Direction.Axis.Z);
    }

    private static AxisExtent extentOf(Rect[] faces, Direction.Axis axis) {
        int min = Integer.MAX_VALUE;
        int end = Integer.MIN_VALUE;
        for (Rect face : faces) {
            min = Math.min(min, axis == Direction.Axis.X ? face.minX() : face.minZ());
            end = Math.max(end, axis == Direction.Axis.X ? face.endX() : face.endZ());
        }

        return new AxisExtent(min, end - 1);
    }

    private static int netSideBlocks(Rect[] faces) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int endX = Integer.MIN_VALUE;
        int endZ = Integer.MIN_VALUE;
        for (Rect face : faces) {
            minX = Math.min(minX, face.minX());
            minZ = Math.min(minZ, face.minZ());
            endX = Math.max(endX, face.endX());
            endZ = Math.max(endZ, face.endZ());
        }

        return Math.max(endX - minX, endZ - minZ);
    }

    private static Crossing[][] crossingsOf(List<CuboidFace> faces, List<CuboidEdge> edges) {
        Crossing[][] crossings = new Crossing[faces.size()][SIDES];
        for (CuboidEdge edge : edges) {
            int first = indexOf(faces, edge.first());
            int second = indexOf(faces, edge.second());
            int firstSide = sideOf(edge.firstSide());
            int secondSide = sideOf(edge.secondSide());
            crossings[first][firstSide] = new Crossing(second, secondSide, edge.transform());
            crossings[second][secondSide] = new Crossing(first, firstSide, edge.transform().inverse());
        }

        return crossings;
    }

    private static int indexOf(List<CuboidFace> faces, CuboidFace.Side side) {
        for (int face = 0; face < faces.size(); face++) {
            if (faces.get(face).side() == side) {
                return face;
            }
        }

        throw new IllegalArgumentException("The atlas has no " + side + " face");
    }

    private static int sideOf(Direction side) {
        return switch (side) {
            case WEST -> WEST;
            case EAST -> EAST;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            default -> throw new IllegalArgumentException("A face has no " + side + " edge");
        };
    }

    static int opposite(int side) {
        return side ^ 1;
    }

    static int faceOf(Rect[] faces, int blockX, int blockZ) {
        for (int face = 0; face < faces.length; face++) {
            if (faces[face].contains(blockX, blockZ)) {
                return face;
            }
        }

        return NO_FACE;
    }

    private int faceOf(int blockX, int blockZ) {
        return faceOf(this.faces, blockX, blockZ);
    }

    private int nearestBand(double x, double z, int blockX, int blockZ) {
        int nearest = NO_BAND;
        double nearestDistance = Double.MAX_VALUE;
        for (int band = 0; band < this.faces.length * SIDES; band++) {
            double distance = this.faces[band / SIDES].bandDistance(band % SIDES, x, z, blockX, blockZ);
            if (distance == NOT_PAST || distance >= nearestDistance) {
                continue;
            }

            nearest = band;
            nearestDistance = distance;
        }

        return nearest;
    }

    private boolean isBandTied(int nearest, double x, double z, int blockX, int blockZ) {
        double nearestDistance = this.faces[nearest / SIDES].bandDistance(nearest % SIDES, x, z, blockX, blockZ);
        for (int band = nearest + 1; band < this.faces.length * SIDES; band++) {
            if (this.faces[band / SIDES].bandDistance(band % SIDES, x, z, blockX, blockZ) == nearestDistance) {
                return true;
            }
        }

        return false;
    }

    private SeamTransform frameMoveOf(double x, double z, int blockX, int blockZ) {
        if (faceOf(blockX, blockZ) != NO_FACE) {
            return SeamTransform.IDENTITY;
        }

        int band = nearestBand(x, z, blockX, blockZ);
        if (band == NO_BAND || isBandTied(band, x, z, blockX, blockZ)) {
            return SeamTransform.IDENTITY;
        }

        return walk(band / SIDES, band % SIDES, blockX, blockZ);
    }

    private SeamTransform moveOf(double x, double z, int blockX, int blockZ) {
        if (faceOf(blockX, blockZ) != NO_FACE) {
            return SeamTransform.IDENTITY;
        }

        int band = nearestBand(x, z, blockX, blockZ);
        if (band == NO_BAND) {
            return SeamTransform.IDENTITY;
        }

        return walk(band / SIDES, band % SIDES, blockX, blockZ);
    }

    private SeamTransform walk(int startFace, int startSide, int startBlockX, int startBlockZ) {
        SeamTransform move = SeamTransform.IDENTITY;
        int face = startFace;
        int side = startSide;
        int blockX = startBlockX;
        int blockZ = startBlockZ;
        while (true) {
            Crossing crossing = this.crossings[face][side];
            int carriedX = crossing.transform().applyCellX(blockX, blockZ);
            int carriedZ = crossing.transform().applyCellZ(blockX, blockZ);
            blockX = carriedX;
            blockZ = carriedZ;
            move = move.then(crossing.transform());
            face = crossing.face();
            if (this.faces[face].contains(blockX, blockZ)) {
                return move;
            }

            side = opposite(crossing.entrySide());
        }
    }

    private SeamTransform moveOfChunk(int chunkX, int chunkZ) {
        int blockX = SectionPos.sectionToBlockCoord(chunkX);
        int blockZ = SectionPos.sectionToBlockCoord(chunkZ);
        return moveOf(blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER, blockX, blockZ);
    }

    private SeamTransform moveOfBlock(int blockX, int blockZ) {
        return moveOf(blockX + CELL_CENTER, blockZ + CELL_CENTER, blockX, blockZ);
    }

    private SeamTransform moveOfCoord(double x, double z) {
        return moveOf(x, z, Mth.floor(x), Mth.floor(z));
    }

    private static Vec3 carryWithinCell(SeamTransform move, Vec3 pos) {
        if (move.isIdentity()) {
            return pos;
        }

        int blockX = Mth.floor(pos.x);
        int blockZ = Mth.floor(pos.z);
        double x = Math.min(move.applyX(pos.x, pos.z), Math.nextDown(move.applyCellX(blockX, blockZ) + 1.0));
        double z = Math.min(move.applyZ(pos.x, pos.z), Math.nextDown(move.applyCellZ(blockX, blockZ) + 1.0));
        return new Vec3(x, pos.y, z);
    }

    private SeamTransform nearestMove(double refX, double refZ, int refBlockX, int refBlockZ,
            double x, double z, int blockX, int blockZ) {
        SeamTransform refMove = frameMoveOf(refX, refZ, refBlockX, refBlockZ);
        SeamTransform targetMove = frameMoveOf(x, z, blockX, blockZ);
        int refFace = faceOf(refMove.applyCellX(refBlockX, refBlockZ), refMove.applyCellZ(refBlockX, refBlockZ));
        int targetFace = faceOf(targetMove.applyCellX(blockX, blockZ), targetMove.applyCellZ(blockX, blockZ));
        if (refFace == NO_FACE || targetFace == NO_FACE || (refFace == targetFace && refMove.equals(targetMove))) {
            return SeamTransform.IDENTITY;
        }

        SeamTransform unfolding = this.unfoldings.nearest(refFace, targetFace,
                refMove.applyX(refX, refZ), refMove.applyZ(refX, refZ),
                targetMove.applyX(x, z), targetMove.applyZ(x, z));
        return targetMove.then(unfolding).then(refMove.inverse());
    }

    private SeamTransform nearestMoveOfChunk(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        int refBlockX = SectionPos.sectionToBlockCoord(refChunkX);
        int refBlockZ = SectionPos.sectionToBlockCoord(refChunkZ);
        int blockX = SectionPos.sectionToBlockCoord(chunkX);
        int blockZ = SectionPos.sectionToBlockCoord(chunkZ);
        return nearestMove(refBlockX + CHUNK_CENTER, refBlockZ + CHUNK_CENTER, refBlockX, refBlockZ,
                blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER, blockX, blockZ);
    }

    private SeamTransform nearestMoveOfBlock(BlockPos ref, BlockPos target) {
        return nearestMoveOfBlock(ref.getX(), ref.getZ(), target.getX(), target.getZ());
    }

    private SeamTransform nearestMoveOfBlock(int refBlockX, int refBlockZ, int blockX, int blockZ) {
        return nearestMove(refBlockX + CELL_CENTER, refBlockZ + CELL_CENTER, refBlockX, refBlockZ,
                blockX + CELL_CENTER, blockZ + CELL_CENTER, blockX, blockZ);
    }

    private static int cornerBlockX(ChunkPos chunk, int corner) {
        return SectionPos.sectionToBlockCoord(chunk.x) + (corner & 1) * LAST_LOCAL_BLOCK;
    }

    private static int cornerBlockZ(ChunkPos chunk, int corner) {
        return SectionPos.sectionToBlockCoord(chunk.z) + (corner >> 1) * LAST_LOCAL_BLOCK;
    }

    private static void addSeatMove(List<DeckTransformation> moves, List<ChunkPos> seats, ChunkPos target,
            SeamTransform move) {
        DeckTransformation carried = carried(move);
        ChunkPos seat = carried.apply(target);
        if (!seats.contains(seat)) {
            seats.add(seat);
            moves.add(carried);
        }
    }

    private SeamTransform nearestMoveOfCoord(double refX, double refZ, double x, double z) {
        return nearestMove(refX, refZ, Mth.floor(refX), Mth.floor(refZ), x, z, Mth.floor(x), Mth.floor(z));
    }

    private static int carriedChunkX(SeamTransform move, int chunkX, int chunkZ) {
        return SectionPos.blockToSectionCoord(move.applyCellX(
                SectionPos.sectionToBlockCoord(chunkX), SectionPos.sectionToBlockCoord(chunkZ)));
    }

    private static int carriedChunkZ(SeamTransform move, int chunkX, int chunkZ) {
        return SectionPos.blockToSectionCoord(move.applyCellZ(
                SectionPos.sectionToBlockCoord(chunkX), SectionPos.sectionToBlockCoord(chunkZ)));
    }

    private static DeckTransformation carried(SeamTransform move) {
        return move.isIdentity() ? DeckTransformation.IDENTITY : new DeckTransformation(move);
    }

    private static IllegalStateException noPeriod() {
        return new IllegalStateException("A cuboid has no period");
    }

    @Override
    public WorldLoopBounds getBounds() {
        throw noPeriod();
    }

    @Override
    public boolean isWrapped() {
        return true;
    }

    @Override
    public boolean isDecomposedPerAxis() {
        return false;
    }

    @Override
    public boolean isPreservingLocalIndices() {
        return false;
    }

    @Override
    public ShapeOptions getOptions() {
        return this.options;
    }

    @Override
    public FoldSlot getSlot() {
        return this.slot;
    }

    @Override
    public WrapDomain getBlockDomain(Direction.Axis axis) {
        throw noPeriod();
    }

    @Override
    public WrapDomain getChunkDomain(Direction.Axis axis) {
        throw noPeriod();
    }

    @Override
    public TranslationLattice getBlockLattice() {
        throw noPeriod();
    }

    @Override
    public TranslationLattice getChunkLattice() {
        throw noPeriod();
    }

    @Override
    public boolean isForeignBlock(Direction.Axis axis, double blockCoord) {
        return false;
    }

    @Override
    public boolean isMeetingForeignBlocks(Direction.Axis axis, double fromBlock, double toBlock) {
        return false;
    }

    @Override
    public boolean isForeignChunk(Direction.Axis axis, int chunkCoord) {
        return false;
    }

    @Override
    public CuboidAtlas getCuboidAtlas() {
        return this.atlas;
    }

    @Override
    public boolean isOver(Vec3 pos) {
        return isOverBlock(Mth.floor(pos.x), Mth.floor(pos.z));
    }

    @Override
    public boolean isOver(BlockPos pos) {
        return isOverBlock(pos.getX(), pos.getZ());
    }

    @Override
    public boolean isOver(ChunkPos pos) {
        return isOverBlock(SectionPos.sectionToBlockCoord(pos.x), SectionPos.sectionToBlockCoord(pos.z));
    }

    private boolean isOverBlock(int blockX, int blockZ) {
        return faceOf(blockX, blockZ) == NO_FACE;
    }

    @Override
    public int chunkOvershoot(ChunkPos pos) {
        int overshoot = Integer.MAX_VALUE;
        for (Rect face : this.faces) {
            overshoot = Math.min(overshoot, face.chunkOvershoot(pos.x, pos.z));
        }

        return overshoot;
    }

    @Override
    public int getMaxViewDistanceChunks() {
        return this.maxViewDistanceChunks;
    }

    @Override
    public Vec3 fold(Vec3 pos) {
        return carryWithinCell(moveOfCoord(pos.x, pos.z), pos);
    }

    @Override
    public BlockPos fold(BlockPos pos) {
        return moveOfBlock(pos.getX(), pos.getZ()).apply(pos);
    }

    @Override
    public ChunkPos fold(ChunkPos pos) {
        SeamTransform move = moveOfChunk(pos.x, pos.z);
        return move.isIdentity()
                ? pos
                : new ChunkPos(carriedChunkX(move, pos.x, pos.z), carriedChunkZ(move, pos.x, pos.z));
    }

    @Override
    public SectionPos fold(SectionPos pos) {
        SeamTransform move = moveOfChunk(pos.x(), pos.z());
        return move.isIdentity()
                ? pos
                : SectionPos.of(carriedChunkX(move, pos.x(), pos.z()), pos.y(), carriedChunkZ(move, pos.x(), pos.z()));
    }

    @Override
    public long foldBlockNode(long blockNode) {
        int x = BlockPos.getX(blockNode);
        int z = BlockPos.getZ(blockNode);
        SeamTransform move = moveOfBlock(x, z);
        return move.isIdentity()
                ? blockNode
                : BlockPos.asLong(move.applyCellX(x, z), BlockPos.getY(blockNode), move.applyCellZ(x, z));
    }

    @Override
    public long foldChunkKey(long chunkKey) {
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        SeamTransform move = moveOfChunk(x, z);
        return move.isIdentity() ? chunkKey : ChunkPos.asLong(carriedChunkX(move, x, z), carriedChunkZ(move, x, z));
    }

    @Override
    public long foldChunkKeyFrom(long refKey, long chunkKey) {
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        SeamTransform move = moveOfChunkFrom(ChunkPos.getX(refKey), ChunkPos.getZ(refKey), x, z);
        return move.isIdentity() ? chunkKey : ChunkPos.asLong(carriedChunkX(move, x, z), carriedChunkZ(move, x, z));
    }

    @Override
    public DeckTransformation deckTransformationFrom(ChunkPos ref, ChunkPos chunk) {
        return carried(moveOfChunkFrom(ref.x, ref.z, chunk.x, chunk.z));
    }

    private SeamTransform moveOfChunkFrom(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        int blockX = SectionPos.sectionToBlockCoord(chunkX);
        int blockZ = SectionPos.sectionToBlockCoord(chunkZ);
        if (faceOf(blockX, blockZ) != NO_FACE) {
            return SeamTransform.IDENTITY;
        }

        int refBlockX = SectionPos.sectionToBlockCoord(refChunkX);
        int refBlockZ = SectionPos.sectionToBlockCoord(refChunkZ);
        int refFace = faceOf(refBlockX, refBlockZ);
        SeamTransform move = refFace == NO_FACE ? null : this.unfoldings.moveAlongLine(refFace,
                refBlockX + CHUNK_CENTER, refBlockZ + CHUNK_CENTER,
                blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER, blockX, blockZ);
        return move == null ? moveOfChunk(chunkX, chunkZ) : move;
    }

    @Override
    public ChunkPos foldFrom(ChunkPos ref, ChunkPos pos) {
        long chunkKey = pos.toLong();
        long folded = foldChunkKeyFrom(ref.toLong(), chunkKey);
        return folded == chunkKey ? pos : new ChunkPos(folded);
    }

    @Override
    public BlockPos foldFrom(Vec3 ref, BlockPos pos) {
        if (faceOf(pos.getX(), pos.getZ()) != NO_FACE) {
            return pos;
        }

        DeckTransformation along = foldTransformationAlong(ref, Vec3.atCenterOf(pos));
        return along == null ? fold(pos) : along.apply(pos);
    }

    @Override
    public long foldSectionNodeFrom(long refNode, long sectionNode) {
        long chunkKey = ChunkPos.asLong(SectionPos.x(sectionNode), SectionPos.z(sectionNode));
        long folded = foldChunkKeyFrom(ChunkPos.asLong(SectionPos.x(refNode), SectionPos.z(refNode)), chunkKey);
        return folded == chunkKey
                ? sectionNode
                : SectionPos.asLong(ChunkPos.getX(folded), SectionPos.y(sectionNode), ChunkPos.getZ(folded));
    }

    @Override
    public long foldSectionNode(long sectionNode) {
        int x = SectionPos.x(sectionNode);
        int z = SectionPos.z(sectionNode);
        SeamTransform move = moveOfChunk(x, z);
        return move.isIdentity()
                ? sectionNode
                : SectionPos.asLong(carriedChunkX(move, x, z), SectionPos.y(sectionNode), carriedChunkZ(move, x, z));
    }

    @Override
    public Folded<Vec3> foldOriented(Vec3 pos) {
        SeamTransform move = moveOfCoord(pos.x, pos.z);
        return new Folded<>(carryWithinCell(move, pos), move.getOrientation());
    }

    @Override
    public Folded<BlockPos> foldOriented(BlockPos pos) {
        SeamTransform move = moveOfBlock(pos.getX(), pos.getZ());
        return new Folded<>(move.apply(pos), move.getOrientation());
    }

    @Override
    public Folded<ChunkPos> foldOriented(ChunkPos pos) {
        SeamTransform move = moveOfChunk(pos.x, pos.z);
        return new Folded<>(carried(move).apply(pos), move.getOrientation());
    }

    @Override
    public DeckTransformation foldTransformation(Vec3 pos) {
        return carried(moveOfCoord(pos.x, pos.z));
    }

    @Override
    public @Nullable DeckTransformation foldTransformationAlong(Vec3 from, Vec3 to) {
        int fromFace = faceOf(Mth.floor(from.x), Mth.floor(from.z));
        if (fromFace == NO_FACE) {
            return null;
        }

        int toBlockX = Mth.floor(to.x);
        int toBlockZ = Mth.floor(to.z);
        if (this.faces[fromFace].contains(toBlockX, toBlockZ)) {
            return DeckTransformation.IDENTITY;
        }

        SeamTransform back = this.unfoldings.moveAlongLine(fromFace, from.x, from.z, to.x, to.z, toBlockX, toBlockZ);
        return back == null ? null : carried(back);
    }

    @Override
    public DeckTransformation deckTransformation(ChunkPos chunk, ChunkPos copy) {
        if (chunk.equals(copy)) {
            return DeckTransformation.IDENTITY;
        }

        SeamTransform chunkMove = moveOfChunk(chunk.x, chunk.z);
        SeamTransform copyMove = moveOfChunk(copy.x, copy.z);
        if (!carried(chunkMove).apply(chunk).equals(carried(copyMove).apply(copy))) {
            throw new IllegalArgumentException(copy + " is not a copy of " + chunk + " on the cuboid");
        }

        return carried(chunkMove.then(copyMove.inverse()));
    }

    @Override
    public Vec3 nearestCopy(Vec3 ref, Vec3 target) {
        return nearestMoveOfCoord(ref.x, ref.z, target.x, target.z).apply(target);
    }

    @Override
    public BlockPos nearestCopy(BlockPos ref, BlockPos target) {
        return nearestMoveOfBlock(ref, target).apply(target);
    }

    @Override
    public ChunkPos nearestCopy(ChunkPos ref, ChunkPos target) {
        return carried(nearestMoveOfChunk(ref.x, ref.z, target.x, target.z)).apply(target);
    }

    @Override
    public long nearestCopyChunkKey(long refKey, long chunkKey) {
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        SeamTransform move = nearestMoveOfChunk(ChunkPos.getX(refKey), ChunkPos.getZ(refKey), x, z);
        return move.isIdentity() ? chunkKey : ChunkPos.asLong(carriedChunkX(move, x, z), carriedChunkZ(move, x, z));
    }

    @Override
    public long nearestCopyBlockNode(long refNode, long blockNode) {
        return nearestCopy(BlockPos.of(refNode), BlockPos.of(blockNode)).asLong();
    }

    @Override
    public Folded<Vec3> nearestCopyOriented(Vec3 ref, Vec3 target) {
        SeamTransform move = nearestMoveOfCoord(ref.x, ref.z, target.x, target.z);
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public Folded<BlockPos> nearestCopyOriented(BlockPos ref, BlockPos target) {
        SeamTransform move = nearestMoveOfBlock(ref, target);
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public Folded<AABB> nearestCopyOriented(Vec3 ref, AABB box) {
        SeamTransform move = nearestMoveOfCoord(ref.x, ref.z,
                SeamBoxes.center(box.minX, box.maxX), SeamBoxes.center(box.minZ, box.maxZ));
        return new Folded<>(move.apply(box), move.getOrientation());
    }

    @Override
    public DeckTransformation nearestCopyTransformation(Vec3 ref, Vec3 target) {
        return carried(nearestMoveOfCoord(ref.x, ref.z, target.x, target.z));
    }

    @Override
    public DeckTransformation nearestCopyTransformation(BlockPos ref, BlockPos target) {
        return carried(nearestMoveOfBlock(ref, target));
    }

    @Override
    public DeckTransformation nearestCopyTransformation(ChunkPos ref, ChunkPos target) {
        return carried(nearestMoveOfChunk(ref.x, ref.z, target.x, target.z));
    }

    @Override
    public List<DeckTransformation> nearestCopyTransformationsInView(ChunkPos ref, ChunkPos target) {
        List<DeckTransformation> moves = new ArrayList<>();
        List<ChunkPos> seats = new ArrayList<>();
        addSeatMove(moves, seats, target, nearestMoveOfChunk(ref.x, ref.z, target.x, target.z));
        for (int refCorner = 0; refCorner < CHUNK_CORNERS; refCorner++) {
            int refBlockX = cornerBlockX(ref, refCorner);
            int refBlockZ = cornerBlockZ(ref, refCorner);
            for (int corner = 0; corner < CHUNK_CORNERS; corner++) {
                addSeatMove(moves, seats, target, nearestMoveOfBlock(refBlockX, refBlockZ,
                        cornerBlockX(target, corner), cornerBlockZ(target, corner)));
            }
        }

        return moves;
    }

    @Override
    public BlockPos reseat(BlockPos pos, ChunkPos copy) {
        return deckTransformation(new ChunkPos(pos), copy).apply(pos);
    }

    @Override
    public double sqrDistanceBlocks(double xFrom, double yFrom, double zFrom, double xTo, double yTo, double zTo) {
        SeamTransform move = nearestMoveOfCoord(xFrom, zFrom, xTo, zTo);
        double dx = move.applyX(xTo, zTo) - xFrom;
        double dy = yTo - yFrom;
        double dz = move.applyZ(xTo, zTo) - zFrom;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public int sqrDistanceChunks(ChunkPos from, ChunkPos to) {
        SeamTransform move = nearestMoveOfChunk(from.x, from.z, to.x, to.z);
        int dx = carriedChunkX(move, to.x, to.z) - from.x;
        int dz = carriedChunkZ(move, to.x, to.z) - from.z;
        return dx * dx + dz * dz;
    }

    @Override
    public boolean isCrossingBounds(AABB box) {
        return this.regions.isCrossing(box);
    }

    @Override
    public boolean isCrossingBounds(BoundingBox region) {
        return this.regions.isCrossing(region);
    }

    @Override
    public List<Folded<AABB>> split(AABB box) {
        return this.regions.split(box);
    }

    @Override
    public List<Folded<BoundingBox>> split(BoundingBox region) {
        return this.regions.split(region);
    }

    @Override
    public boolean areRegionsOverlapping(BoundingBox first, BoundingBox second) {
        return this.regions.areRegionsOverlapping(first, second);
    }

    @Override
    public List<DeckTransformation> copiesTouching(BoundingBox region, int reachLaps) {
        return this.regions.copiesTouching(region, reachLaps);
    }

    @Override
    public boolean isFoldedOntoItself(BoundingBox region) {
        return this.regions.isFoldedOntoItself(region);
    }

    @Override
    public boolean isCoveringEmptyCorner(BoundingBox region) {
        return this.regions.isCoveringEmptyCorner(region);
    }

    @Override
    public @Nullable AxisExtent getExtentBlocks(Direction.Axis axis) {
        return switch (axis) {
            case X -> this.extentX;
            case Z -> this.extentZ;
            case Y -> null;
        };
    }

    @Override
    public List<ChunkPos> copiesInReach(ChunkPos ref, ChunkPos target, int reachChunks) {
        List<ChunkPos> copies = new ArrayList<>();
        copies.add(nearestCopy(ref, target));
        int refBlockX = SectionPos.sectionToBlockCoord(ref.x);
        int refBlockZ = SectionPos.sectionToBlockCoord(ref.z);
        int blockX = SectionPos.sectionToBlockCoord(target.x);
        int blockZ = SectionPos.sectionToBlockCoord(target.z);
        SeamTransform refMove = frameMoveOf(refBlockX + CHUNK_CENTER, refBlockZ + CHUNK_CENTER, refBlockX, refBlockZ);
        SeamTransform targetMove = frameMoveOf(blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER, blockX, blockZ);
        int refFace = faceOf(refMove.applyCellX(refBlockX, refBlockZ), refMove.applyCellZ(refBlockX, refBlockZ));
        int targetFace = faceOf(targetMove.applyCellX(blockX, blockZ), targetMove.applyCellZ(blockX, blockZ));
        if (refFace == NO_FACE || targetFace == NO_FACE) {
            return copies;
        }

        List<SeamTransform> straight = this.unfoldings.straightMoves(refFace, targetFace,
                refMove.applyX(refBlockX + CHUNK_CENTER, refBlockZ + CHUNK_CENTER),
                refMove.applyZ(refBlockX + CHUNK_CENTER, refBlockZ + CHUNK_CENTER),
                targetMove.applyX(blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER),
                targetMove.applyZ(blockX + CHUNK_CENTER, blockZ + CHUNK_CENTER));
        for (SeamTransform unfolding : straight) {
            ChunkPos copy = carried(targetMove.then(unfolding).then(refMove.inverse())).apply(target);
            if (ref.getChessboardDistance(copy) <= reachChunks && !copies.contains(copy)) {
                copies.add(copy);
            }
        }

        return copies;
    }

    @Override
    public boolean canFitInHalfBlocks(Direction.Axis axis, double spanBlocks) {
        return 2 * spanBlocks <= (double) this.smallestEdgeChunks * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    @Override
    public boolean canFitInHalfChunks(Direction.Axis axis, double spanChunks) {
        return 2 * spanChunks <= this.smallestEdgeChunks;
    }

    @Override
    public int stepsToCoverTheWorld(int step) {
        return step <= 0 ? Integer.MAX_VALUE : Math.ceilDiv(this.netSideBlocks, step);
    }
}
