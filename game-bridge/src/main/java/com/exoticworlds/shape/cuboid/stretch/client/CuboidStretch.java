package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import org.joml.Vector2d;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.engine.client.ClientFrame;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;
import com.exoticworlds.shape.cuboid.stretch.CornerStretch;
import com.exoticworlds.shape.cuboid.stretch.PictureHeading;
import com.exoticworlds.shape.cuboid.stretch.VertexApproach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public final class CuboidStretch {
    private static final int RANGE_SLACK_CHUNKS = 3;
    private static final double YAW_OF_EAST_DEGREES = -90.0;
    private static final PictureHeading HEADING = new PictureHeading();

    private static boolean isCuboid;
    private static boolean isDrawable = true;
    private static @Nullable Approach approach;
    private static volatile @Nullable StretchFrame frame;
    private static StretchFrame.@Nullable Placement listedPlacement;

    private record Approach(WorldFold fold, VertexApproach toVertex, Vector2d vertex, Vector2d towardPlayer) {
    }

    public static void beginCamera(Entity viewer, float partialTicks) {
        WorldFold fold = ClientFrame.getFold();
        CuboidAtlas atlas = fold instanceof CuboidFold cuboid ? cuboid.getAtlas() : null;
        isCuboid = atlas != null;
        approach = fold != null && atlas != null && viewer.level() instanceof ClientLevel level
                ? approachOf(level, fold, atlas, viewer.getPosition(partialTicks)) : null;
        Approach seen = approach;
        if (seen == null || !isDrawable) {
            HEADING.forget();
            return;
        }

        VertexApproach toVertex = seen.toVertex();
        double clientAngle = Math.atan2(seen.towardPlayer().y, seen.towardPlayer().x);
        double turn = HEADING.advance(toVertex.vertex(), toVertex.distance(), toVertex.coneAngle(), clientAngle,
                headingOf(viewer.getYRot()));
        if (turn != 0.0 && viewer instanceof LocalPlayer player) {
            PlayerTurn.turn(player, turn);
        }
    }

    public static float shownYaw(float yaw) {
        double heading = headingOf(yaw);
        return yaw + (float) Math.toDegrees(HEADING.shownHeading(heading) - heading);
    }

    private static double headingOf(float yaw) {
        return Math.toRadians(yaw - YAW_OF_EAST_DEGREES);
    }

    public static void beginFrame(ClientLevel level, Vec3 eye) {
        Approach seen = approach;
        frame = seen == null ? null
                : new StretchFrame(level, seen.fold(), seen.vertex(), seen.towardPlayer(),
                        new Vector2d(eye.x, eye.z).sub(seen.vertex()), CornerStretch.at(seen.toVertex().distance()));
    }

    private static @Nullable Approach approachOf(ClientLevel level, WorldFold fold, CuboidAtlas atlas, Vec3 player) {
        ChunkPos clientChunk = new ChunkPos(
                SectionPos.posToSectionCoord(player.x), SectionPos.posToSectionCoord(player.z));
        LevelChunk chunk = HeldChunks.heldAt(level, clientChunk);
        HeldChunkSeats.Seat seat = HeldChunkSeats.client().seatOf(level, fold, chunk, clientChunk);
        Vec3 inChunk = seat.toCanonical().applyToDelta(player.subtract(centerOf(clientChunk, player.y)));
        Vec3 canonical = centerOf(seat.canonical(), player.y).add(inChunk);
        VertexApproach toVertex = VertexApproach.nearest(atlas, canonical.x, canonical.z);
        if (toVertex == null || toVertex.distance() > rangeBlocks(fold)) {
            return null;
        }

        FoldOrientation toClient = seat.toCanonical().inverse();
        Vector2d fromVertex = turned(toClient, toVertex.fromVertex().x(), toVertex.fromVertex().y());
        Vector2d toward = turned(toClient, toVertex.towardPlayer().x(), toVertex.towardPlayer().y());
        Vector2d vertex = new Vector2d(Math.rint(player.x - fromVertex.x), Math.rint(player.z - fromVertex.y));
        return new Approach(fold, toVertex, vertex, toward);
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

    public static @Nullable StretchValues prepareDraw(BooleanSupplier isReady) {
        if (isCuboid) {
            isDrawable = isReady.getAsBoolean();
            frame = isDrawable ? frame : null;
        }

        return getValues();
    }

    public static @Nullable StretchValues getValues() {
        StretchFrame current = frame;
        return current == null ? null : current.values();
    }

    static @Nullable StretchFrame getFrame() {
        return frame;
    }

    public static boolean tryTakePictureMove() {
        StretchFrame current = frame;
        StretchFrame.Placement before = listedPlacement;
        listedPlacement = current == null ? null : current.placement();
        return !Objects.equals(before, listedPlacement);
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
