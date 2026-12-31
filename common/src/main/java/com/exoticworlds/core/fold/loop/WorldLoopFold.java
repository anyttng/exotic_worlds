package com.exoticworlds.core.fold.loop;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldSlot;
import com.exoticworlds.core.fold.LatticeCopies;
import com.exoticworlds.core.fold.PackedCells;
import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.PositionFold;
import com.exoticworlds.core.fold.SeamBoxes;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;
import com.exoticworlds.core.world.WorldLoopBounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class WorldLoopFold extends PositionFold implements PeriodicFold {
    private final TranslationLattice blockLattice;
    private final TranslationLattice chunkLattice;

    private final WorldLoopBounds bounds;

    private final boolean isWrapped;

    private final ShapeOptions options;

    private final FoldSlot slot = new FoldSlot();

    private final int maxViewDistanceChunks;

    public WorldLoopFold(WorldLoopBounds bounds, ShapeOptions options) {
        this(bounds, options,
                TranslationLattice.unskewed(blockDomainFor(bounds.x()), blockDomainFor(bounds.z())),
                TranslationLattice.unskewed(chunkDomainFor(bounds.x()), chunkDomainFor(bounds.z())));
    }

    protected WorldLoopFold(WorldLoopBounds bounds, ShapeOptions options, TranslationLattice blockLattice,
            TranslationLattice chunkLattice) {
        super(true);
        this.bounds = bounds;
        boolean isXLooped = bounds.x() instanceof AxisBounds.Looped;
        boolean isZLooped = bounds.z() instanceof AxisBounds.Looped;
        this.isWrapped = isXLooped || isZLooped;
        this.options = options;
        this.maxViewDistanceChunks = bounds.getMaxViewDistanceChunks();

        this.blockLattice = blockLattice;
        this.chunkLattice = chunkLattice;
    }

    private static WrapDomain chunkDomainFor(AxisBounds axis) {
        return switch (axis) {
            case AxisBounds.Looped looped -> new WrapDomain(looped.minChunk(), looped.maxChunk());
            case AxisBounds.Unbounded() -> new WrapDomain.Noop();
        };
    }

    private static WrapDomain blockDomainFor(AxisBounds axis) {
        return switch (axis) {
            case AxisBounds.Looped looped -> new WrapDomain(looped.getMinBlock(), looped.getMaxBlock());
            case AxisBounds.Unbounded() -> new WrapDomain.Noop();
        };
    }

    @Override
    public boolean isCrossingBounds(AABB box) {
        return SeamBoxes.isCrossing(this.blockLattice.getX(), this.blockLattice.getZ(), box);
    }

    private List<AABB> splitAcrossBounds(AABB box) {
        if (!isCrossingBounds(box)) {
            return List.of(box);
        }

        List<double[]> xSpans = this.blockLattice.getX().spans(box.minX, box.maxX);
        List<double[]> zSpans = this.blockLattice.getZ().spans(box.minZ, box.maxZ);
        List<AABB> pieces = new ArrayList<>(xSpans.size() * zSpans.size());
        for (double[] xSpan : xSpans) {
            for (double[] zSpan : zSpans) {
                pieces.add(new AABB(xSpan[0], box.minY, zSpan[0], xSpan[1], box.maxY, zSpan[1]));
            }
        }

        return pieces;
    }

    @Override
    public boolean isCrossingBounds(BoundingBox region) {
        return SeamBoxes.isCrossing(this.blockLattice.getX(), this.blockLattice.getZ(), region);
    }

    private List<BoundingBox> splitAcrossBounds(BoundingBox region) {
        if (!isCrossingBounds(region)) {
            return List.of(region);
        }

        List<int[]> xSpans = this.blockLattice.getX().cellSpans(region.minX(), region.maxX());
        List<int[]> zSpans = this.blockLattice.getZ().cellSpans(region.minZ(), region.maxZ());
        List<BoundingBox> pieces = new ArrayList<>(xSpans.size() * zSpans.size());
        for (int[] xSpan : xSpans) {
            for (int[] zSpan : zSpans) {
                pieces.add(new BoundingBox(xSpan[0], region.minY(), zSpan[0], xSpan[1], region.maxY(), zSpan[1]));
            }
        }

        return pieces;
    }

    @Override
    public boolean areRegionsOverlapping(BoundingBox first, BoundingBox second) {
        return this.blockLattice.getX().isOverlapping(first.minX(), first.maxX(), second.minX(), second.maxX())
                && this.blockLattice.getZ().isOverlapping(first.minZ(), first.maxZ(), second.minZ(), second.maxZ())
                && first.minY() <= second.maxY() && second.minY() <= first.maxY();
    }

    @Override
    public List<DeckTransformation> copiesTouching(BoundingBox region, int reachLaps) {
        if (reachLaps < 0) {
            throw new IllegalArgumentException("A copy reach is never negative, got " + reachLaps);
        }

        int[] lapsX = this.blockLattice.getX().laps(region.minX(), region.maxX());
        int[] lapsZ = this.blockLattice.getZ().laps(region.minZ(), region.maxZ());
        int firstX = Math.max(lapsX[0], -reachLaps);
        int lastX = Math.min(lapsX[1], reachLaps);
        int firstZ = Math.max(lapsZ[0], -reachLaps);
        int lastZ = Math.min(lapsZ[1], reachLaps);
        if (firstX > lastX || firstZ > lastZ) {
            return List.of();
        }

        List<DeckTransformation> copies = new ArrayList<>((lastX - firstX + 1) * (lastZ - firstZ + 1));
        boolean isIdentityTouching = firstX <= 0 && 0 <= lastX && firstZ <= 0 && 0 <= lastZ;
        if (isIdentityTouching) {
            copies.add(DeckTransformation.IDENTITY);
        }

        for (int lapX = firstX; lapX <= lastX; lapX++) {
            for (int lapZ = firstZ; lapZ <= lastZ; lapZ++) {
                if (lapX == 0 && lapZ == 0) {
                    continue;
                }

                copies.add(new DeckTransformation(SeamTransform.translation(
                        Math.multiplyExact(lapX, this.blockLattice.getX().domainLength),
                        Math.multiplyExact(lapZ, this.blockLattice.getZ().domainLength))));
            }
        }

        return copies;
    }

    @Override
    public boolean isFoldedOntoItself(BoundingBox region) {
        return this.blockLattice.getX().isFoldedOntoItself(region.getXSpan())
                || this.blockLattice.getZ().isFoldedOntoItself(region.getZSpan());
    }

    @Override
    public int stepsToCoverTheWorld(int step) {
        return Math.max(this.blockLattice.getX().stepsToCoverTheWorld(step),
                this.blockLattice.getZ().stepsToCoverTheWorld(step));
    }

    @Override
    public List<ChunkPos> copiesInReach(ChunkPos ref, ChunkPos target, int reachChunks) {
        return LatticeCopies.inReach(this.chunkLattice, ref, nearestCopy(ref, target), reachChunks);
    }

    @Override
    public boolean canFitInHalfBlocks(Direction.Axis axis, double spanBlocks) {
        return this.blockLattice.getAxis(axis).canFitInHalf(spanBlocks);
    }

    @Override
    public boolean canFitInHalfChunks(Direction.Axis axis, double spanChunks) {
        return this.chunkLattice.getAxis(axis).canFitInHalf(spanChunks);
    }

    @Override
    public @Nullable CuboidAtlas getCuboidAtlas() {
        return null;
    }

    @Override
    public int getMaxViewDistanceChunks() {
        return maxViewDistanceChunks;
    }

    @Override
    public boolean isOver(Vec3 pos) {
        return this.blockLattice.getX().isOver(pos.x) || this.blockLattice.getZ().isOver(pos.z);
    }

    @Override
    public boolean isOver(BlockPos pos) {
        return this.blockLattice.getX().isOver(pos.getX()) || this.blockLattice.getZ().isOver(pos.getZ());
    }

    @Override
    public boolean isOver(ChunkPos pos) {
        return this.chunkLattice.getX().isOver(ChunkPositions.getX(pos))
                || this.chunkLattice.getZ().isOver(ChunkPositions.getZ(pos));
    }

    @Override
    public int chunkOvershoot(ChunkPos pos) {
        return Math.max(this.chunkLattice.getX().overshoot(ChunkPositions.getX(pos)),
                this.chunkLattice.getZ().overshoot(ChunkPositions.getZ(pos)));
    }

    @Override
    public String toString() {
        return "WorldLoopFold[x=" + bounds.x().getSpanText() + ", z=" + bounds.z().getSpanText() + "]";
    }

    @Override
    public boolean isWrapped() {
        return this.isWrapped;
    }

    @Override
    public WorldLoopBounds getBounds() {
        return this.bounds;
    }

    // mc/26.3: Map Frontiers reads a period through it, up to this line.
    @Override
    public boolean isDecomposedPerAxis() {
        return true;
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
    public TranslationLattice getBlockLattice() {
        return this.blockLattice;
    }

    @Override
    public TranslationLattice getChunkLattice() {
        return this.chunkLattice;
    }

    @Override
    public Vec3 fold(Vec3 pos) {
        if (!this.blockLattice.getX().isOver(pos.x) && !this.blockLattice.getZ().isOver(pos.z)) {
            return pos;
        }

        return new Vec3(this.blockLattice.getX().wrap(pos.x), pos.y, this.blockLattice.getZ().wrap(pos.z));
    }

    @Override
    public Vec3 nearestCopy(Vec3 ref, Vec3 target) {
        double nearestX = this.blockLattice.getX().unwrapAround(ref.x, target.x);
        double nearestZ = this.blockLattice.getZ().unwrapAround(ref.z, target.z);
        return nearestX == target.x && nearestZ == target.z ? target : new Vec3(nearestX, target.y, nearestZ);
    }

    @Override
    protected SeamTransform foldMoveOfPoint(double x, double z) {
        return translation(this.blockLattice.getX().shiftOver(x), this.blockLattice.getZ().shiftOver(z));
    }

    @Override
    protected SeamTransform nearestMoveOfPoint(double refX, double refZ, double x, double z) {
        return translation(this.blockLattice.getX().shiftToward(refX, x),
                this.blockLattice.getZ().shiftToward(refZ, z));
    }

    @Override
    protected SeamTransform nearestMoveOfBlock(int refBlockX, int refBlockZ, int blockX, int blockZ) {
        return translation(this.blockLattice.getX().shiftToward(refBlockX, blockX),
                this.blockLattice.getZ().shiftToward(refBlockZ, blockZ));
    }

    @Override
    protected SeamTransform nearestMoveOfChunk(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        return translation(
                SectionPos.sectionToBlockCoord(this.chunkLattice.getX().unwrapAround(refChunkX, chunkX) - chunkX),
                SectionPos.sectionToBlockCoord(this.chunkLattice.getZ().unwrapAround(refChunkZ, chunkZ) - chunkZ));
    }

    private static SeamTransform translation(int shiftX, int shiftZ) {
        return shiftX == 0 && shiftZ == 0 ? SeamTransform.IDENTITY : SeamTransform.translation(shiftX, shiftZ);
    }

    @Override
    protected long foldBlockCells(int blockX, int blockZ) {
        return PackedCells.pack(this.blockLattice.getX().wrap(blockX), this.blockLattice.getZ().wrap(blockZ));
    }

    @Override
    protected long foldChunkCells(int chunkX, int chunkZ) {
        return PackedCells.pack(this.chunkLattice.getX().wrap(chunkX), this.chunkLattice.getZ().wrap(chunkZ));
    }

    @Override
    protected long nearestBlockCells(int refBlockX, int refBlockZ, int blockX, int blockZ) {
        return PackedCells.pack(this.blockLattice.getX().unwrapAround(refBlockX, blockX),
                this.blockLattice.getZ().unwrapAround(refBlockZ, blockZ));
    }

    @Override
    protected long nearestChunkCells(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        return PackedCells.pack(this.chunkLattice.getX().unwrapAround(refChunkX, chunkX),
                this.chunkLattice.getZ().unwrapAround(refChunkZ, chunkZ));
    }

    @Override
    public DeckTransformation deckTransformation(ChunkPos chunk, ChunkPos copy) {
        int deltaX = ChunkPositions.getX(copy) - ChunkPositions.getX(chunk);
        int deltaZ = ChunkPositions.getZ(copy) - ChunkPositions.getZ(chunk);
        if (deltaX == 0 && deltaZ == 0) {
            return DeckTransformation.IDENTITY;
        }

        requireCopy(chunk, copy);
        return new DeckTransformation(SeamTransform.translation(
                SectionPos.sectionToBlockCoord(deltaX), SectionPos.sectionToBlockCoord(deltaZ)));
    }

    private void requireCopy(ChunkPos chunk, ChunkPos copy) {
        if (!this.chunkLattice.getX().isCopy(ChunkPositions.getX(chunk), ChunkPositions.getX(copy))
                || !this.chunkLattice.getZ().isCopy(ChunkPositions.getZ(chunk), ChunkPositions.getZ(copy))) {
            throw new IllegalArgumentException(copy + " is not a copy of " + chunk + " in " + this);
        }
    }

    @Override
    public double sqrDistanceBlocks(double xFrom, double yFrom, double zFrom, double xTo, double yTo, double zTo) {
        double dx = this.blockLattice.getX().unwrapAround(xFrom, xTo) - xFrom;
        double dy = yTo - yFrom;
        double dz = this.blockLattice.getZ().unwrapAround(zFrom, zTo) - zFrom;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public int sqrDistanceChunks(ChunkPos from, ChunkPos to) {
        int fromX = ChunkPositions.getX(from);
        int fromZ = ChunkPositions.getZ(from);
        int dx = this.chunkLattice.getX().unwrapAround(fromX, ChunkPositions.getX(to)) - fromX;
        int dz = this.chunkLattice.getZ().unwrapAround(fromZ, ChunkPositions.getZ(to)) - fromZ;
        return dx * dx + dz * dz;
    }

    @Override
    public List<Folded<AABB>> split(AABB box) {
        return foldedAll(splitAcrossBounds(box));
    }

    @Override
    public List<Folded<BoundingBox>> split(BoundingBox region) {
        return foldedAll(splitAcrossBounds(region));
    }

    private static <T> List<Folded<T>> foldedAll(List<T> pieces) {
        List<Folded<T>> oriented = new ArrayList<>(pieces.size());
        for (T piece : pieces) {
            oriented.add(Folded.of(piece));
        }

        return oriented;
    }

    @Override
    public Folded<AABB> nearestCopyOriented(Vec3 ref, AABB box) {
        int shiftX = this.blockLattice.getX().shiftToward(ref.x, SeamBoxes.center(box.minX, box.maxX));
        int shiftZ = this.blockLattice.getZ().shiftToward(ref.z, SeamBoxes.center(box.minZ, box.maxZ));
        return Folded.of(shiftX == 0 && shiftZ == 0 ? box : SeamTransform.translation(shiftX, shiftZ).apply(box));
    }
}
