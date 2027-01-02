package com.exoticworlds.core.fold.transform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record DeckTransformation(SeamTransform blockTransform) {
    public static final DeckTransformation IDENTITY = new DeckTransformation(SeamTransform.IDENTITY);

    public boolean isIdentity() {
        return this.blockTransform.isIdentity();
    }

    public FoldOrientation getOrientation() {
        return this.blockTransform.getOrientation();
    }

    public DeckTransformation inverse() {
        if (isIdentity()) {
            return this;
        }

        return new DeckTransformation(this.blockTransform.inverse());
    }

    public DeckTransformation then(DeckTransformation next) {
        if (next.isIdentity()) {
            return this;
        }

        return isIdentity() ? next : new DeckTransformation(this.blockTransform.then(next.blockTransform));
    }

    public Vec3 apply(Vec3 pos) {
        return this.blockTransform.apply(pos);
    }

    public BlockPos apply(BlockPos pos) {
        return this.blockTransform.apply(pos);
    }

    public ChunkPos apply(ChunkPos chunk) {
        if (isIdentity()) {
            return chunk;
        }

        int blockX = chunk.getMinBlockX();
        int blockZ = chunk.getMinBlockZ();
        return new ChunkPos(
                SectionPos.blockToSectionCoord(this.blockTransform.applyCellX(blockX, blockZ)),
                SectionPos.blockToSectionCoord(this.blockTransform.applyCellZ(blockX, blockZ)));
    }

    public AABB apply(AABB box) {
        return this.blockTransform.apply(box);
    }

    public BoundingBox apply(BoundingBox box) {
        return this.blockTransform.apply(box);
    }
}
