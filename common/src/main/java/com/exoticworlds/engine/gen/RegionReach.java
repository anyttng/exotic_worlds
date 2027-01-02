package com.exoticworlds.engine.gen;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.fold.NearestCopy;

import net.minecraft.world.level.ChunkPos;

public record RegionReach(@Nullable WorldFold fold, ChunkPos center, int reachChunks, DeckTransformation frame) {
    public static RegionReach of(@Nullable WorldFold fold, ChunkPos center, int reachChunks) {
        return new RegionReach(fold, center, reachChunks, DeckTransformation.IDENTITY);
    }

    public RegionReach framedBy(DeckTransformation placementToRegion) {
        return new RegionReach(this.fold, this.center, this.reachChunks, placementToRegion);
    }

    public @Nullable ChunkPos restatedName(int chunkX, int chunkZ) {
        if (this.fold == null) {
            return null;
        }

        ChunkPos framed = this.frame.isIdentity() ? null : this.frame.apply(new ChunkPos(chunkX, chunkZ));
        if (framed == null ? isInsideTheReach(chunkX, chunkZ)
                : isInsideTheReach(ChunkPositions.getX(framed), ChunkPositions.getZ(framed))) {
            return framed;
        }

        ChunkPos nearest = NearestCopy.toward(this.fold, this.center, framed == null ? new ChunkPos(chunkX, chunkZ) : framed);
        return ChunkPositions.getX(nearest) == chunkX && ChunkPositions.getZ(nearest) == chunkZ ? null : nearest;
    }

    public DeckTransformation restatingMove(int chunkX, int chunkZ) {
        if (this.fold == null || (this.frame.isIdentity() && isInsideTheReach(chunkX, chunkZ))) {
            return DeckTransformation.IDENTITY;
        }

        ChunkPos framed = this.frame.apply(new ChunkPos(chunkX, chunkZ));
        return isInsideTheReach(ChunkPositions.getX(framed), ChunkPositions.getZ(framed))
                ? this.frame
                : this.frame.then(this.fold.nearestCopyTransformation(this.center, framed));
    }

    public DeckTransformation moveToAnsweredChunk(int chunkX, int chunkZ) {
        if (this.fold == null) {
            return DeckTransformation.IDENTITY;
        }

        ChunkPos raw = new ChunkPos(chunkX, chunkZ);
        DeckTransformation restating = restatingMove(chunkX, chunkZ);
        return restating.then(this.fold.deckTransformationFrom(this.center, restating.apply(raw)));
    }

    private boolean isInsideTheReach(int chunkX, int chunkZ) {
        return this.center.getChessboardDistance(chunkX, chunkZ) < this.reachChunks;
    }
}
