package com.exoticworlds.shape.cuboid.stretch.client;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.shape.cuboid.stretch.CornerStretch;
import com.exoticworlds.shape.cuboid.stretch.CutSeat;
import com.exoticworlds.shape.cuboid.stretch.DrawnBounds;
import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

final class StretchFrame {
    private static final double CHUNK_CENTER_BLOCKS = 8.0;

    record Placement(Vector2dc vertex, Vector2dc towardPlayer, double farWeight) {
    }

    private record ChunkSeat(CutSeat seat, boolean isGroundHeld) {
    }

    private final ClientLevel level;
    private final WorldFold fold;
    private final Vector2dc vertex;
    private final Vector2dc towardPlayer;
    private final Vector2dc cameraFromVertex;
    private final CornerStretch stretch;
    private final Vector2dc drawnCamera;
    private final Long2ObjectOpenHashMap<ChunkSeat> chunkSeats = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<DrawnBounds> drawnSections = new Long2ObjectOpenHashMap<>();

    private @Nullable Frustum culled;
    private @Nullable EntityFrustum entityFrustum;

    StretchFrame(ClientLevel level, WorldFold fold, Vector2dc vertex, Vector2dc towardPlayer, Vector2dc cameraFromVertex,
            CornerStretch stretch) {
        this.level = level;
        this.fold = fold;
        this.vertex = vertex;
        this.towardPlayer = towardPlayer;
        this.cameraFromVertex = cameraFromVertex;
        this.stretch = stretch;
        this.drawnCamera = stretch.drawnOffset(towardPlayer, cameraFromVertex);
    }

    StretchValues values() {
        return new StretchValues(this.cameraFromVertex, this.drawnCamera,
                this.towardPlayer.normalize(new Vector2d()), (float) this.stretch.farWeight());
    }

    Placement placement() {
        return new Placement(this.vertex, this.towardPlayer.normalize(new Vector2d()), this.stretch.farWeight());
    }

    AABB drawnBox(AABB box) {
        DrawnBounds ground = new DrawnBounds(box.minX, box.minZ, box.maxX, box.maxZ);
        DrawnBounds drawn = box.getXsize() == SectionPos.SECTION_SIZE
                ? this.drawnSections.computeIfAbsent(ChunkPositions.pack(
                        SectionPos.posToSectionCoord(box.minX), SectionPos.posToSectionCoord(box.minZ)),
                        column -> drawnBounds(ground))
                : drawnBounds(ground);
        return new AABB(drawn.minX(), box.minY, drawn.minZ(), drawn.maxX(), box.maxY, drawn.maxZ());
    }

    EntityFrustum entityFrustum(Frustum frustum) {
        EntityFrustum held = this.entityFrustum;
        if (held == null || this.culled != frustum) {
            held = new EntityFrustum(frustum, this);
            this.entityFrustum = held;
            this.culled = frustum;
        }

        return held;
    }

    private DrawnBounds drawnBounds(DrawnBounds ground) {
        return DrawnBounds.of(this.stretch, this.towardPlayer, ground.moved(-this.vertex.x(), -this.vertex.y()))
                .moved(this.vertex.x() + this.cameraFromVertex.x() - this.drawnCamera.x(),
                        this.vertex.y() + this.cameraFromVertex.y() - this.drawnCamera.y());
    }

    boolean isDrawnElsewhere(int chunkX, int chunkZ) {
        ChunkSeat chunkSeat = chunkSeatOf(chunkX, chunkZ);
        return !chunkSeat.isGroundHeld() || chunkSeat.seat() != CutSeat.HELD;
    }

    DrawnPlace placeAt(double x, double z) {
        int chunkX = SectionPos.blockToSectionCoord(Mth.floor(x));
        int chunkZ = SectionPos.blockToSectionCoord(Mth.floor(z));
        return DrawnPlace.of(this.stretch, this.towardPlayer, new Vector2d(x, z).sub(this.vertex),
                centerFromVertex(new ChunkPos(chunkX, chunkZ)), chunkSeatOf(chunkX, chunkZ).seat())
                .moved(this.vertex, this.vertex.add(this.cameraFromVertex, new Vector2d()).sub(this.drawnCamera));
    }

    private ChunkSeat chunkSeatOf(int chunkX, int chunkZ) {
        return this.chunkSeats.computeIfAbsent(ChunkPositions.pack(chunkX, chunkZ), this::findChunkSeat);
    }

    private ChunkSeat findChunkSeat(long chunkKey) {
        ChunkPos chunk = ChunkPositions.unpack(chunkKey);
        ChunkPos canonical = heldGround(chunk);
        if (canonical == null) {
            return new ChunkSeat(CutSeat.HELD, false);
        }

        Vector2d fromVertex = centerFromVertex(chunk);
        for (CutSeat seat : CutSeat.values()) {
            if (seat != CutSeat.HELD && isTwinDrawn(fromVertex, canonical, seat)) {
                return new ChunkSeat(seat, true);
            }
        }

        return new ChunkSeat(CutSeat.HELD, true);
    }

    private Vector2d centerFromVertex(ChunkPos chunk) {
        return new Vector2d(chunk.getMinBlockX(), chunk.getMinBlockZ())
                .add(CHUNK_CENTER_BLOCKS, CHUNK_CENTER_BLOCKS)
                .sub(this.vertex);
    }

    private boolean isTwinDrawn(Vector2dc fromVertex, ChunkPos canonical, CutSeat seat) {
        Vector2d twin = seat.apply(fromVertex);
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
