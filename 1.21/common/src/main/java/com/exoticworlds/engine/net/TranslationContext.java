package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.ForeignFrames;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.RelativePosition;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.HeldArea;
import com.exoticworlds.platform.Platforms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public record TranslationContext(
        WorldFold fold,
        ClientPosition clientPosition,
        IntFunction<RegistryFriendlyByteBuf> bufferFactory,
        ResourceKey<Level> dimension,
        int trackedViewDistanceChunks,
        int heldViewDistanceChunks,
        IntFunction<@Nullable Vec3> entityPosition,
        IntFunction<TagPositions.@Nullable Subject> entity,
        Runnable rebase,
        SeatPass seatPass,
        boolean isSendingChunkSeats) {

    // Two chunks: one of lighting border vanilla tracks past the view, one more where it forgets what fell out.
    private static final int VIEW_REACH_SLACK_CHUNKS = 2;

    // Vanilla's own floor for a client's requested view distance, below which ChunkMap will not go.
    private static final int MIN_VIEW_DISTANCE_CHUNKS = 2;

    private static final double REACH_MARGIN_BLOCKS =
            (double) CoordinateConstants.VIEW_DISTANCE_MARGIN_CHUNKS * CoordinateConstants.CHUNK_WIDTH_BLOCKS;

    public TranslationContext(WorldFold fold, ClientPosition clientPosition,
            IntFunction<RegistryFriendlyByteBuf> bufferFactory, ResourceKey<Level> dimension, int trackedViewDistanceChunks,
            int heldViewDistanceChunks, IntFunction<@Nullable Vec3> entityPosition,
            IntFunction<TagPositions.@Nullable Subject> entity, Runnable rebase, boolean isSendingChunkSeats) {
        this(fold, clientPosition, bufferFactory, dimension, trackedViewDistanceChunks, heldViewDistanceChunks, entityPosition,
                entity, rebase, new SeatPass(), isSendingChunkSeats);
    }

    public static TranslationContext followingCamera(ServerPlayer player, WorldFold fold) {
        ClientPosition.of(player).followCamera(player);
        return of(player, fold);
    }

    public static TranslationContext of(ServerPlayer player, WorldFold fold) {
        int trackedViewDistanceChunks = trackedViewDistanceChunksOf(player, fold);
        return new TranslationContext(
                fold,
                ClientPosition.of(player),
                Platforms.get().packetBuffers(player),
                player.level().dimension(),
                trackedViewDistanceChunks,
                getHeldViewDistanceChunks(player, trackedViewDistanceChunks),
                entityId -> getPosition(player, entityId),
                entityId -> getSubject(player, entityId),
                () -> ClientPosition.rebase(player),
                !fold.isPreservingLocalIndices() && Platforms.get().canSendChunkSeats(player));
    }

    private static int trackedViewDistanceChunksOf(ServerPlayer player, WorldFold fold) {
        int serverViewDistanceChunks = player.level().getServer().getPlayerList().getViewDistance();
        return fold.limitViewDistance(
                Mth.clamp(player.requestedViewDistance(), MIN_VIEW_DISTANCE_CHUNKS, serverViewDistanceChunks));
    }

    private static int getHeldViewDistanceChunks(ServerPlayer player, int trackedViewDistanceChunks) {
        return player.getChunkTrackingView() instanceof ChunkTrackingView.Positioned view
                ? view.viewDistance()
                : trackedViewDistanceChunks;
    }

    private static @Nullable Vec3 getPosition(ServerPlayer player, int entityId) {
        Entity entity = player.level().getEntity(entityId);
        return entity == null ? null : entity.position();
    }

    private static TagPositions.@Nullable Subject getSubject(ServerPlayer player, int entityId) {
        Entity entity = player.level().getEntity(entityId);
        return entity == null
                ? null
                : new TagPositions.Subject(entity.getClass(), BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public BlockPos toClient(BlockPos pos) {
        return toClient(pos, ChunkTraffic.MOD_REWRITER);
    }

    BlockPos toClient(BlockPos pos, ChunkTraffic traffic) {
        ChunkPos chunkPos = new ChunkPos(pos);
        return fold.isPreservingLocalIndices()
                ? PositionSeats.movedToChunk(pos, toClient(chunkPos, traffic))
                : toClientMove(chunkPos, traffic).apply(pos);
    }

    public ChunkPos toClient(ChunkPos chunkPos) {
        return toClient(chunkPos, ChunkTraffic.MOD_REWRITER);
    }

    public ChunkPos toClient(ChunkPos chunkPos, ChunkTraffic traffic) {
        if (!fold.isPreservingLocalIndices()) {
            return toClientMove(chunkPos, traffic).apply(chunkPos);
        }

        ChunkPos anchor = getChunkAnchor();
        ChunkPos clientPos = clientPosition.nearestCopy(fold, anchor, chunkPos);
        int viewReachChunks = getViewReachChunks();
        ChunkPos seat = isForeign(chunkPos)
                ? clientPos
                : PositionSeats.seatOf(this, chunkPos, clientPos, anchor, viewReachChunks);
        if (seat != null) {
            return seat;
        }

        guardView(traffic, chunkPos, clientPos, anchor, viewReachChunks);
        return clientPos;
    }

    public DeckTransformation toClientMove(ChunkPos chunkPos, ChunkTraffic traffic) {
        List<DeckTransformation> standing = clientPosition.getSeats().standingMoves(chunkPos);
        return standing == null ? toUnseatedMove(chunkPos, traffic) : answered(chunkPos, standing);
    }

    DeckTransformation toClientChunkMove(Object packet, ChunkPos chunkPos, ChunkTraffic traffic) {
        List<DeckTransformation> sending = clientPosition.getSeats().sendingMoves(packet, chunkPos);
        if (sending == null) {
            DeckTransformation move = toUnseatedMove(chunkPos, traffic);
            if (!isForeign(chunkPos)) {
                clientPosition.getSeats().standBeforeSeating(chunkPos, move);
            }

            return move;
        }

        DeckTransformation move = answered(chunkPos, sending);
        if (!sending.isEmpty()) {
            clientPosition.getSeats().stand(chunkPos, move);
        }

        return move;
    }

    boolean isStanding(ChunkPos chunkPos) {
        return clientPosition.getSeats().isStanding(chunkPos);
    }

    private DeckTransformation answered(ChunkPos chunkPos, List<DeckTransformation> seats) {
        if (seats.isEmpty()) {
            seatPass.sawNoSeat();
            return clientPosition.nearestCopyTransformation(fold, getChunkAnchor(), chunkPos);
        }

        seatPass.sawSeats(seats.size());
        int answered = seatPass.getAnswered();
        return answered < seats.size() ? seats.get(answered) : seats.getFirst();
    }

    private DeckTransformation toUnseatedMove(ChunkPos chunkPos, ChunkTraffic traffic) {
        ChunkPos anchor = getChunkAnchor();
        List<DeckTransformation> viewMoves = clientPosition.nearestCopyTransformationsInView(fold, anchor, chunkPos);
        DeckTransformation clientMove = viewMoves.getFirst();
        if (isForeign(chunkPos)) {
            return clientMove;
        }

        ChunkPos clientPos = clientMove.apply(chunkPos);
        int viewReachChunks = getViewReachChunks();
        if (isWithinView(clientPos, anchor, viewReachChunks)) {
            return answered(chunkPos, seatMovesInsideView(chunkPos, viewMoves, anchor, viewReachChunks));
        }

        DeckTransformation remoteMove = moveOutsideView(chunkPos);
        if (remoteMove != null) {
            return remoteMove;
        }

        guardView(traffic, chunkPos, clientPos, anchor, viewReachChunks);
        return clientMove;
    }

    private @Nullable DeckTransformation moveOutsideView(ChunkPos chunkPos) {
        DeckTransformation areaMove = heldAreaMove(chunkPos);
        if (areaMove != null) {
            return areaMove;
        }

        ChunkPos cameraChunk = clientPosition.getCameraChunk();
        return cameraChunk == null ? null : clientPosition.nearestCopyTransformation(fold, cameraChunk, chunkPos);
    }

    // mc/1.21: Vista's zone re-check asks where a held zone's center would be seated now.
    public ChunkPos viewSeat(ChunkPos chunkPos) {
        ChunkPos anchor = getChunkAnchor();
        ChunkPos clientPos = clientPosition.nearestCopy(fold, anchor, chunkPos);
        ChunkPos cameraChunk = clientPosition.getCameraChunk();
        return cameraChunk == null || isWithinView(clientPos, anchor, getViewReachChunks())
                ? clientPos
                : clientPosition.nearestCopy(fold, cameraChunk, chunkPos);
    }

    private List<DeckTransformation> seatMovesInsideView(ChunkPos chunkPos, List<DeckTransformation> viewMoves,
            ChunkPos anchor, int viewReachChunks) {
        DeckTransformation clientMove = viewMoves.getFirst();
        DeckTransformation cameraMove = cameraMoveInsideView(chunkPos, clientMove.apply(chunkPos), viewReachChunks);
        List<HeldArea> areas = clientPosition.getHeldAreas();
        if (viewMoves.size() == 1 && cameraMove == null && areas.isEmpty()) {
            return viewMoves;
        }

        List<DeckTransformation> seats = new ArrayList<>();
        seats.add(clientMove);
        for (DeckTransformation viewMove : viewMoves) {
            if (isWithinView(viewMove.apply(chunkPos), anchor, viewReachChunks)) {
                addSeat(seats, chunkPos, viewMove);
            }
        }

        if (cameraMove != null) {
            addSeat(seats, chunkPos, cameraMove);
        }

        for (HeldArea area : areas) {
            DeckTransformation areaMove = area.moveOf(clientPosition, fold, chunkPos);
            if (areaMove != null) {
                addSeat(seats, chunkPos, areaMove);
            }
        }

        return seats;
    }

    private static void addSeat(List<DeckTransformation> seats, ChunkPos chunkPos, DeckTransformation move) {
        ChunkPos seat = move.apply(chunkPos);
        for (DeckTransformation held : seats) {
            if (held.apply(chunkPos).equals(seat)) {
                return;
            }
        }

        seats.add(move);
    }

    private @Nullable DeckTransformation cameraMoveInsideView(ChunkPos chunkPos, ChunkPos clientPos,
            int viewReachChunks) {
        ChunkPos cameraChunk = clientPosition.getCameraChunk();
        if (cameraChunk == null) {
            return null;
        }

        DeckTransformation cameraMove = clientPosition.nearestCopyTransformation(fold, cameraChunk, chunkPos);
        ChunkPos cameraPos = cameraMove.apply(chunkPos);
        return !cameraPos.equals(clientPos) && isWithinView(cameraPos, cameraChunk, viewReachChunks)
                ? cameraMove
                : null;
    }

    private @Nullable DeckTransformation heldAreaMove(ChunkPos chunkPos) {
        for (HeldArea area : clientPosition.getHeldAreas()) {
            DeckTransformation move = area.moveOf(clientPosition, fold, chunkPos);
            if (move != null) {
                return move;
            }
        }

        return null;
    }

    private @Nullable Vec3 heldAreaCopy(Vec3 position) {
        if (clientPosition.getHeldAreas().isEmpty()) {
            return null;
        }

        ChunkPos chunkPos = new ChunkPos(
                SectionPos.blockToSectionCoord(position.x), SectionPos.blockToSectionCoord(position.z));
        ChunkPos anchor = getChunkAnchor();
        if (isWithinView(clientPosition.nearestCopy(fold, anchor, chunkPos), anchor, getViewReachChunks())) {
            return null;
        }

        DeckTransformation areaMove = heldAreaMove(chunkPos);
        return areaMove == null ? null : areaMove.apply(position);
    }

    private void guardView(ChunkTraffic traffic, ChunkPos chunkPos, ChunkPos clientPos, ChunkPos anchor,
            int viewReachChunks) {
        if (isChunkOutOfView(Direction.Axis.X, clientPos.x - anchor.x, viewReachChunks)
                || isChunkOutOfView(Direction.Axis.Z, clientPos.z - anchor.z, viewReachChunks)) {
            warnings().warnChunkFarFromAnchor("A " + traffic.getKey() + " chunk", chunkPos, clientPos, anchor,
                    viewReachChunks);
        }
    }

    private boolean isForeign(ChunkPos chunkPos) {
        return ForeignFrames.isForeignChunk(fold, Direction.Axis.X, chunkPos.x)
                || ForeignFrames.isForeignChunk(fold, Direction.Axis.Z, chunkPos.z);
    }

    static boolean isWithinView(ChunkPos pos, ChunkPos center, int viewReachChunks) {
        return Math.abs(pos.x - center.x) <= viewReachChunks && Math.abs(pos.z - center.z) <= viewReachChunks;
    }

    private ChunkPos getChunkAnchor() {
        ChunkPos heldCacheCenter = clientPosition.getHeldCacheCenter();
        return heldCacheCenter == null ? clientPosition.getAnchorChunk() : heldCacheCenter;
    }

    public ChunkPos toClientCacheCenter(ChunkPos chunkPos) {
        ChunkPos clientPos = nearestCopy(chunkPos);
        clientPosition.setHeldCacheCenter(clientPos);
        return clientPos;
    }

    public ChunkPos nearestCopy(ChunkPos chunkPos) {
        return nearestCopy(fold, clientPosition, chunkPos);
    }

    public BlockPos nearestCopy(BlockPos pos) {
        return nearestCopy(fold, clientPosition, pos);
    }

    public static ChunkPos nearestCopy(WorldFold fold, ClientPosition clientPosition, ChunkPos chunkPos) {
        return clientPosition.nearestCopy(fold, clientPosition.getAnchorChunk(), chunkPos);
    }

    public static BlockPos nearestCopy(WorldFold fold, ClientPosition clientPosition, BlockPos pos) {
        return clientPosition.nearestCopyTransformation(fold, clientPosition.getAnchorChunk(), new ChunkPos(pos))
                .apply(pos);
    }

    List<ChunkPos> forgetSeats(Object packet, ChunkPos chunkPos) {
        if (fold.isPreservingLocalIndices()) {
            return forgetCandidates(chunkPos);
        }

        List<ChunkPos> standing = clientPosition.getSeats().forgetSeats(packet, chunkPos);
        return standing == null ? clientPosition.getSeats().withoutStanding(forgetCandidates(chunkPos)) : standing;
    }

    public List<ChunkPos> forgetCandidates(ChunkPos chunkPos) {
        return fold.isPreservingLocalIndices()
                ? PositionSeats.forgetCandidates(this, chunkPos, getChunkAnchor())
                : seatsOf(chunkPos);
    }

    private List<ChunkPos> seatsOf(ChunkPos chunkPos) {
        ChunkPos anchor = getChunkAnchor();
        List<DeckTransformation> viewMoves = clientPosition.nearestCopyTransformationsInView(fold, anchor, chunkPos);
        ChunkPos clientPos = viewMoves.getFirst().apply(chunkPos);
        if (isForeign(chunkPos)) {
            return List.of(clientPos);
        }

        int viewReachChunks = getViewReachChunks();
        if (!isWithinView(clientPos, anchor, viewReachChunks)) {
            DeckTransformation remoteMove = moveOutsideView(chunkPos);
            return List.of(remoteMove == null ? clientPos : remoteMove.apply(chunkPos));
        }

        List<ChunkPos> seats = new ArrayList<>();
        for (DeckTransformation move : seatMovesInsideView(chunkPos, viewMoves, anchor, viewReachChunks)) {
            seats.add(move.apply(chunkPos));
        }

        return seats;
    }

    private int getViewReachChunks() {
        return viewReachChunks(heldViewDistanceChunks);
    }

    static int viewReachChunks(int viewDistanceChunks) {
        return viewDistanceChunks + VIEW_REACH_SLACK_CHUNKS;
    }

    public Vec3 toClientRelative(Vec3 position, boolean isRelativeX, boolean isRelativeZ, PacketReach reach) {
        Vec3 anchor = clientPosition.anchor(position.y);
        Vec3 clientPos = RelativePosition.moved(position, isRelativeX, isRelativeZ, anchor,
                held -> clientPosition.nearestCopy(fold, anchor, held));
        if (!isRelativeX) {
            guardReach(reach, Direction.Axis.X, position.x, clientPos.x, anchor.x);
        }
        if (!isRelativeZ) {
            guardReach(reach, Direction.Axis.Z, position.z, clientPos.z, anchor.z);
        }
        return clientPos;
    }

    public PacketReach getTrackedReach() {
        return PacketReach.tracked(trackedViewDistanceChunks);
    }

    private void guardReach(PacketReach reach, Direction.Axis axis, double serverValue, double clientValue,
            double anchor) {
        if (!isWithinReach(clientValue, anchor, reach) && !ForeignFrames.isForeignBlock(fold, axis, serverValue)
                && fold.canFitInHalfBlocks(axis, reachSpanBlocks(reach))) {
            warnings().warnCoordFarFromAnchor(reach, axis, serverValue, clientValue, anchor);
        }
    }

    private boolean isChunkOutOfView(Direction.Axis axis, int delta, int viewReachChunks) {
        return Math.abs(delta) > viewReachChunks && fold.canFitInHalfChunks(axis, viewSpanChunks(viewReachChunks));
    }

    static boolean isWithinReach(double clientValue, double anchor, PacketReach reach) {
        return Math.abs(clientValue - anchor) <= reach.blocks() + reach.slackBlocks();
    }

    static double reachSpanBlocks(PacketReach reach) {
        return reach.blocks() + reach.slackBlocks() + REACH_MARGIN_BLOCKS;
    }

    static int viewSpanChunks(int viewReachChunks) {
        return viewReachChunks + CoordinateConstants.VIEW_DISTANCE_MARGIN_CHUNKS;
    }

    private TranslationWarnings warnings() {
        return new TranslationWarnings(clientPosition.getTranslationWarnGates(), dimension.location());
    }

    public Vec3 toClient(Vec3 position) {
        return toClient(position, getTrackedReach());
    }

    public Vec3 toClientMeasured(Vec3 position, String kind) {
        double blocks = MeasuredReach.getBlocks();
        return blocks == MeasuredReach.UNMEASURED
                ? nearestCopy(position)
                : toClient(position, PacketReach.measured(kind, blocks));
    }

    public Vec3 toClient(Vec3 position, PacketReach reach) {
        Vec3 areaPos = heldAreaCopy(position);
        if (areaPos != null) {
            return areaPos;
        }

        Vec3 anchor = clientPosition.anchor(position.y);
        Vec3 clientPos = clientPosition.nearestCopy(fold, anchor, position);
        guardReach(reach, Direction.Axis.X, position.x, clientPos.x, anchor.x);
        guardReach(reach, Direction.Axis.Z, position.z, clientPos.z, anchor.z);
        return clientPos;
    }

    public Vec3 nearestCopy(Vec3 position) {
        return clientPosition.nearestCopy(fold, clientPosition.anchor(position.y), position);
    }

    public DeckTransformation nearestCopyTransformation(Vec3 position) {
        return clientPosition.nearestCopyTransformation(fold, clientPosition.anchor(position.y), position);
    }

    public BlockPos toServer(BlockPos pos) {
        return fold.isPreservingLocalIndices() ? fold.fold(pos) : toServerMove(Vec3.atCenterOf(pos)).apply(pos);
    }

    public WorldFold.Folded<BlockPos> toServerOriented(BlockPos pos) {
        if (fold.isPreservingLocalIndices()) {
            return fold.foldOriented(pos);
        }

        DeckTransformation move = toServerMove(Vec3.atCenterOf(pos));
        return new WorldFold.Folded<>(move.apply(pos), move.getOrientation());
    }

    public Vec3 toServer(Vec3 position) {
        return fold.isPreservingLocalIndices() ? fold.fold(position) : toServerMove(position).apply(position);
    }

    public ChunkPos toServer(ChunkPos chunkPos) {
        return fold.isPreservingLocalIndices()
                ? fold.fold(chunkPos)
                : toServerMove(Vec3.atCenterOf(chunkPos.getMiddleBlockPosition(0))).apply(chunkPos);
    }

    public DeckTransformation toServerMove(Vec3 clientPoint) {
        return fold.isPreservingLocalIndices()
                ? fold.foldTransformation(clientPoint)
                : clientPosition.toServerMove(fold, clientPoint);
    }
}
