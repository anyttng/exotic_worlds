package com.exoticworlds.engine.seam;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.exoticworlds.accessors.ClientPositionHolder;
import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.ForeignFrames;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.LogRateGate;
import com.exoticworlds.engine.LogRateGates;
import com.exoticworlds.engine.fold.SeamDelta;
import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ClientPosition {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Written on the server thread and read on the network thread, so the five values change together or not at all.
    private record Mirror(double x, double z, @Nullable ResourceKey<Level> space, @Nullable Level level,
            WorldFold fold) {
    }

    private record CameraCopy(double x, double z, boolean isLeft) {
    }

    public record BorderCenter(double x, double z) {
    }

    private volatile Mirror mirror = new Mirror(0.0, 0.0, null, null, WorldFolds.NOOP);

    private volatile @Nullable CameraCopy cameraCopy;

    private volatile @Nullable BlockPos heldSpawn;

    private volatile @Nullable BorderCenter heldBorderCenter;

    // One record because the two coordinates and their space are one fact: written on the server thread, read on the network thread.
    private volatile @Nullable ChunkPos heldCacheCenter;

    private volatile List<HeldArea> heldAreas = List.of();

    private volatile @Nullable Vec3 heldStackAnchor;

    private final LogRateGate warnGate = new LogRateGate();

    private final LogRateGates translationWarnGates = new LogRateGates();

    public LogRateGates getTranslationWarnGates() {
        return translationWarnGates;
    }

    public static ClientPosition of(ServerPlayer player) {
        return ((ClientPositionHolder) player.connection).exotic_worlds$getClientPosition();
    }

    public double getX() {
        return getSeededMirror().x();
    }

    public double getZ() {
        return getSeededMirror().z();
    }

    private Mirror getSeededMirror() {
        Mirror currMirror = this.mirror;
        if (currMirror.space() == null) {
            throw new IllegalStateException("ClientPosition mirror read before the first rebase seeded it");
        }
        return currMirror;
    }

    public void set(Vec3 reported, MirrorWriter writer) {
        Mirror currMirror = this.mirror;
        boolean isReportedForeign = isForeign(currMirror.fold(), reported);
        Vec3 world = isReportedForeign ? ForeignFrames.seatInWorld(currMirror.level(), reported) : reported;
        if (isReportedForeign && isForeign(currMirror.fold(), world)) {
            return;
        }

        Vec3 seated = clientCopy(writer, isReportedForeign, currMirror, world);
        checkStep(writer, stepOrigin(writer, currMirror), seated);
        this.mirror = new Mirror(seated.x, seated.z, currMirror.space(), currMirror.level(), currMirror.fold());
        if (writer == MirrorWriter.POSITION_PACKET) {
            this.cameraCopy = null;
        }
    }

    private Mirror stepOrigin(MirrorWriter writer, Mirror currMirror) {
        CameraCopy copy = this.cameraCopy;
        return writer == MirrorWriter.POSITION_PACKET && copy != null
                ? new Mirror(copy.x(), copy.z(), currMirror.space(), currMirror.level(), currMirror.fold())
                : currMirror;
    }

    public void followCamera(ServerPlayer player) {
        Entity camera = PlayerCameras.getCamera(player);
        followCamera(camera == player ? null : camera.position(), camera.level().dimension());
    }

    public void followCamera(@Nullable Vec3 camera, ResourceKey<Level> dimension) {
        CameraCopy copy = this.cameraCopy;
        if (camera == null) {
            if (copy != null && !copy.isLeft()) {
                this.cameraCopy = new CameraCopy(copy.x(), copy.z(), true);
            }
            return;
        }

        Mirror currMirror = this.mirror;
        if (!dimension.equals(currMirror.space())) {
            return;
        }

        Vec3 seated = currMirror.fold().nearestCopy(anchor(currMirror, copy, 0.0),
                new Vec3(camera.x, 0.0, camera.z));
        this.cameraCopy = new CameraCopy(seated.x, seated.z, false);
    }

    public void dropLeftCamera() {
        CameraCopy copy = this.cameraCopy;
        if (copy != null && copy.isLeft()) {
            this.cameraCopy = null;
        }
    }

    public Vec3 anchor(double y) {
        return anchor(getSeededMirror(), this.cameraCopy, y);
    }

    public ChunkPos getAnchorChunk() {
        return chunkOf(anchor(0.0));
    }

    public @Nullable ChunkPos getCameraChunk() {
        CameraCopy copy = this.cameraCopy;
        return copy == null || copy.isLeft() ? null : chunkOf(new Vec3(copy.x(), 0.0, copy.z()));
    }

    public ChunkPos getSeatChunk() {
        return chunkOf(seat(getSeededMirror(), 0.0));
    }

    private static Vec3 anchor(Mirror currMirror, @Nullable CameraCopy copy, double y) {
        return copy == null || copy.isLeft()
                ? new Vec3(currMirror.x(), y, currMirror.z())
                : new Vec3(copy.x(), y, copy.z());
    }

    private Vec3 seat(Mirror currMirror, double y) {
        CameraCopy copy = this.cameraCopy;
        return copy == null ? new Vec3(currMirror.x(), y, currMirror.z()) : new Vec3(copy.x(), y, copy.z());
    }

    public boolean isForDimension(ResourceKey<Level> dimension) {
        return dimension.equals(this.mirror.space());
    }

    public static void rebase(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }

        WorldFold fold = WorldLoopAttachments.getFold(player.level());
        Vec3 position = new Vec3(player.getX(), player.getY(), player.getZ());
        Vec3 world = isForeign(fold, position) ? ForeignFrames.seatInWorld(player.level(), position) : position;
        Vec3 folded = fold.fold(world);
        of(player).rebase(folded.x, folded.z, player.level().dimension(), player.level(), fold);
    }

    public void rebase(double x, double z, ResourceKey<Level> dimension, @Nullable Level level,
            WorldFold fold) {
        this.mirror = new Mirror(x, z, dimension, level, fold);
        this.cameraCopy = null;
        this.heldSpawn = null;
        this.heldBorderCenter = null;
        this.heldCacheCenter = null;
        this.heldAreas = List.of();
        this.heldStackAnchor = null;
    }

    public @Nullable Vec3 getHeldStackAnchor() {
        return this.heldStackAnchor;
    }

    public void setHeldStackAnchor(Vec3 heldStackAnchor) {
        this.heldStackAnchor = heldStackAnchor;
    }

    public @Nullable BlockPos getHeldSpawn() {
        return this.heldSpawn;
    }

    public void setHeldSpawn(BlockPos heldSpawn) {
        this.heldSpawn = heldSpawn;
    }

    public @Nullable BorderCenter getHeldBorderCenter() {
        return this.heldBorderCenter;
    }

    public void setHeldBorderCenter(BorderCenter heldBorderCenter) {
        this.heldBorderCenter = heldBorderCenter;
    }

    public @Nullable ChunkPos getHeldCacheCenter() {
        return this.heldCacheCenter;
    }

    public void setHeldCacheCenter(ChunkPos heldCacheCenter) {
        this.heldCacheCenter = heldCacheCenter;
    }

    public List<HeldArea> getHeldAreas() {
        return this.heldAreas;
    }

    // mc/1.21: Vista's zone payload rewriter holds each zone at the seat it sends the zone's center to.
    public void setHeldAreas(List<HeldArea> heldAreas) {
        this.heldAreas = List.copyOf(heldAreas);
    }

    public ChunkPos getChunk() {
        Mirror currMirror = getSeededMirror();
        return chunkOf(new Vec3(currMirror.x(), 0.0, currMirror.z()));
    }

    private static ChunkPos chunkOf(Vec3 position) {
        return new ChunkPos(SectionPos.blockToSectionCoord(position.x), SectionPos.blockToSectionCoord(position.z));
    }

    public FoldOrientation orientation(WorldFold fold) {
        Mirror currMirror = getSeededMirror();
        return orientationAt(fold, new Vec3(currMirror.x(), 0.0, currMirror.z()));
    }

    public static FoldOrientation orientationAt(WorldFold fold, Vec3 clientPoint) {
        return fold.isPreservingLocalIndices()
                ? FoldOrientation.IDENTITY
                : fold.foldTransformation(clientPoint).getOrientation().inverse();
    }

    public Vec3 destinationOf(WorldFold fold, Vec3 position, Set<RelativeMovement> relatives) {
        Mirror currMirror = getSeededMirror();
        boolean isRelativeX = relatives.contains(RelativeMovement.X);
        boolean isRelativeZ = relatives.contains(RelativeMovement.Z);
        if (isRelativeX && isRelativeZ) {
            Vec3 step = orientation(fold).applyToDelta(SeamDelta.fold(fold, position.x, position.z));
            return new Vec3(currMirror.x() + step.x, position.y, currMirror.z() + step.z);
        }

        Vec3 reported = new Vec3(
                isRelativeX ? currMirror.x() + position.x : position.x,
                position.y,
                isRelativeZ ? currMirror.z() + position.z : position.z);
        Vec3 seat = isRelativeX || isRelativeZ
                ? new Vec3(currMirror.x(), position.y, currMirror.z())
                : seat(currMirror, position.y);
        return fold.nearestCopy(seat, reported);
    }

    // The sub-level pose carries a rotation, so the world X of a foreign value depends on all three of its axes.
    private static boolean isForeign(WorldFold fold, Vec3 position) {
        TranslationLattice lattice = fold.getBlockLattice();
        return lattice.getX().isForeign(position.x) || lattice.getZ().isForeign(position.z);
    }

    // destinationOf unwraps a server value already, but it bails on a foreign one, so a seated value arrives raw.
    private static Vec3 clientCopy(MirrorWriter writer, boolean isSeated, Mirror currMirror, Vec3 reported) {
        return writer.isSeatingNeeded() || isSeated
                ? currMirror.fold().nearestCopy(new Vec3(currMirror.x(), reported.y, currMirror.z()), reported)
                : reported;
    }

    private void checkStep(MirrorWriter writer, Mirror from, Vec3 to) {
        Vec3 step = new Vec3(to.x - from.x(), 0.0, to.z - from.z());
        if (SeamDelta.fold(from.fold(), step).equals(step) || !warnGate.tryPass()) {
            return;
        }

        LOGGER.warn("Half-world step invariant violated in {} by {}: mirror stepped from ({}, {}) to ({}, {}) without a rebase",
                spaceName(from.space()), writer.getKey(), from.x(), from.z(), to.x, to.z);
    }

    private static Object spaceName(@Nullable ResourceKey<Level> space) {
        return space == null ? "unseeded space" : space.location();
    }
}
