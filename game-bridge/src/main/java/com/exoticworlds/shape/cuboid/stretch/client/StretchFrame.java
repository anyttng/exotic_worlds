package com.exoticworlds.shape.cuboid.stretch.client;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.engine.client.HeldChunks;
import com.exoticworlds.shape.cuboid.stretch.CornerStretch;
import com.exoticworlds.shape.cuboid.stretch.CutSeat;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

final class StretchFrame {
    private static final double CHUNK_CENTER_BLOCKS = 8.0;

    private final ClientLevel level;
    private final WorldFold fold;
    private final Vector2dc vertex;
    private final Vector2dc towardPlayer;
    private final Vector2dc cameraFromVertex;
    private final CornerStretch stretch;
    private final Long2BooleanOpenHashMap drawnElsewhere = new Long2BooleanOpenHashMap();

    StretchFrame(ClientLevel level, WorldFold fold, Vector2dc vertex, Vector2dc towardPlayer, Vector2dc cameraFromVertex,
            CornerStretch stretch) {
        this.level = level;
        this.fold = fold;
        this.vertex = vertex;
        this.towardPlayer = towardPlayer;
        this.cameraFromVertex = cameraFromVertex;
        this.stretch = stretch;
    }

    StretchValues values() {
        return new StretchValues(this.cameraFromVertex,
                this.stretch.drawnOffset(this.towardPlayer, this.cameraFromVertex),
                this.towardPlayer.normalize(new Vector2d()), (float) this.stretch.farWeight(),
                (float) this.stretch.turn());
    }

    boolean isDrawnElsewhere(int chunkX, int chunkZ) {
        return this.drawnElsewhere.computeIfAbsent(ChunkPositions.pack(chunkX, chunkZ), this::isGroundElsewhere);
    }

    private boolean isGroundElsewhere(long chunkKey) {
        ChunkPos chunk = ChunkPositions.unpack(chunkKey);
        Vector2d fromVertex = new Vector2d(chunk.getMinBlockX(), chunk.getMinBlockZ())
                .add(CHUNK_CENTER_BLOCKS, CHUNK_CENTER_BLOCKS)
                .sub(this.vertex);
        ChunkPos canonical = heldGround(chunk);
        return canonical == null || isTwinDrawn(fromVertex, canonical, true) || isTwinDrawn(fromVertex, canonical, false);
    }

    private boolean isTwinDrawn(Vector2dc fromVertex, ChunkPos canonical, boolean isClockwise) {
        Vector2d twin = CutSeat.twinOf(fromVertex, isClockwise);
        if (!CutSeat.isTwinDrawn(this.towardPlayer, fromVertex, twin)) {
            return false;
        }

        twin.add(this.vertex);
        return canonical.equals(heldGround(new ChunkPos(
                SectionPos.blockToSectionCoord(Mth.floor(twin.x)), SectionPos.blockToSectionCoord(Mth.floor(twin.y)))));
    }

    private @Nullable ChunkPos heldGround(ChunkPos clientChunk) {
        LevelChunk chunk = HeldChunks.heldAt(this.level, clientChunk);
        return chunk == null ? null
                : HeldChunkSeats.client().seatOf(this.level, this.fold, chunk, clientChunk).canonical();
    }
}
