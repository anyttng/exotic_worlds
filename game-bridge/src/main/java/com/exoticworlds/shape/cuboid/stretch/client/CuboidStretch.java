package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.function.BooleanSupplier;

import org.joml.Vector2d;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.client.ClientFrame;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.engine.client.HeldChunks;
import com.exoticworlds.shape.cuboid.stretch.CornerStretch;
import com.exoticworlds.shape.cuboid.stretch.SectorTurn;
import com.exoticworlds.shape.cuboid.stretch.VertexApproach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public final class CuboidStretch {
    private static final int RANGE_SLACK_CHUNKS = 3;
    private static final SectorTurn TURN = new SectorTurn();

    private static StretchRule rule = StretchRule.PROPOSED;
    private static boolean isCuboid;
    private static volatile @Nullable StretchFrame frame;

    public static void setRule(StretchRule chosen) {
        rule = chosen;
        TURN.forget();
    }

    public static void beginFrame(ClientLevel level, @Nullable Entity viewer, Vec3 eye, float partialTicks) {
        WorldFold fold = ClientFrame.getFold();
        CuboidAtlas atlas = fold == null ? null : fold.getCuboidAtlas();
        isCuboid = atlas != null;
        frame = fold == null || atlas == null || rule == StretchRule.OFF ? null
                : frameOf(level, fold, atlas, viewer, eye, partialTicks);
        if (frame == null) {
            TURN.forget();
        }
    }

    private static @Nullable StretchFrame frameOf(ClientLevel level, WorldFold fold, CuboidAtlas atlas,
            @Nullable Entity viewer, Vec3 eye, float partialTicks) {
        if (viewer == null) {
            return null;
        }

        Vec3 player = viewer.getPosition(partialTicks);
        ChunkPos clientChunk = new ChunkPos(
                SectionPos.posToSectionCoord(player.x), SectionPos.posToSectionCoord(player.z));
        LevelChunk chunk = HeldChunks.heldAt(level, clientChunk);
        HeldChunkSeats.Seat seat = HeldChunkSeats.client().seatOf(level, fold, chunk, clientChunk);
        Vec3 inChunk = seat.toCanonical().applyToDelta(player.subtract(centerOf(clientChunk, player.y)));
        Vec3 canonical = centerOf(seat.canonical(), player.y).add(inChunk);
        VertexApproach approach = VertexApproach.nearest(atlas, canonical.x, canonical.z);
        if (approach == null || approach.distance() > rangeBlocks(fold)) {
            return null;
        }

        FoldOrientation toClient = seat.toCanonical().inverse();
        Vector2d fromVertex = turned(toClient, approach.fromVertex().x(), approach.fromVertex().y());
        Vector2d toward = turned(toClient, approach.towardPlayer().x(), approach.towardPlayer().y());
        Vector2d vertex = new Vector2d(Math.rint(player.x - fromVertex.x), Math.rint(player.z - fromVertex.y));
        CornerStretch stretch = TURN.advance(approach.vertex(), approach.distance(), approach.coneAngle(),
                Math.atan2(toward.y, toward.x));
        return new StretchFrame(level, fold, vertex, toward, new Vector2d(eye.x, eye.z).sub(vertex),
                rule == StretchRule.ORIGINAL ? CornerStretch.ORIGINAL : stretch);
    }

    private static Vec3 centerOf(ChunkPos chunk, double y) {
        return new Vec3(chunk.getMinBlockX() + SectionPos.SECTION_HALF_SIZE, y,
                chunk.getMinBlockZ() + SectionPos.SECTION_HALF_SIZE);
    }

    private static Vector2d turned(FoldOrientation orientation, double x, double z) {
        Vec3 turned = orientation.applyToDelta(new Vec3(x, 0.0, z));
        return new Vector2d(turned.x, turned.z);
    }

    private static double rangeBlocks(WorldFold fold) {
        int viewChunks = fold.limitViewDistance(Minecraft.getInstance().options.getEffectiveRenderDistance());
        return SectionPos.sectionToBlockCoord(viewChunks + RANGE_SLACK_CHUNKS);
    }

    public static @Nullable StretchValues prepareDraw(BooleanSupplier isDrawable) {
        if (isCuboid && !isDrawable.getAsBoolean()) {
            frame = null;
        }

        return getValues();
    }

    public static @Nullable StretchValues getValues() {
        StretchFrame current = frame;
        return current == null ? null : current.values();
    }

    public static boolean isActive() {
        return frame != null;
    }

    public static boolean isDrawnElsewhere(int chunkX, int chunkZ) {
        StretchFrame current = frame;
        return current != null && current.isDrawnElsewhere(chunkX, chunkZ);
    }

    private CuboidStretch() {
    }
}
