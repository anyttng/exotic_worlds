package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.seam.VertexLoopWalk.FOLD;
import static com.exoticworlds.engine.seam.VertexLoopWalk.VERTEX;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.HeldArea;
import com.exoticworlds.engine.seam.MirrorWriter;
import com.exoticworlds.engine.seam.SeatChanges;
import com.exoticworlds.engine.seam.VertexLoopWalk;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class VertexChunkSeatsTest {
    private static final int VIEW_DISTANCE_CHUNKS = 5;
    private static final int STORAGE_RADIUS_CHUNKS = VIEW_DISTANCE_CHUNKS + 3;
    private static final int STORAGE_WIDTH_CHUNKS = 2 * STORAGE_RADIUS_CHUNKS + 1;
    private static final int EVERY_CHUNK = Integer.MAX_VALUE;
    private static final int SLOW_CHUNKS_PER_TICK = 9;
    private static final long SEED = 11L;
    private static final int RANDOM_MOVES = 150;
    private static final double RANDOM_SPAN_BLOCKS = 96.0;
    private static final int WALK_STEPS = 8;
    private static final double WALK_STEP_BLOCKS = 4.0;
    private static final int FORGET_SWEEP_CHUNKS = 8;
    private static final Vec3 PLAYER = VERTEX.add(24.0, 0.0, 24.0);
    private static final Vec3 CAMERA = VERTEX.add(-30.0, 0.0, 40.0);
    private static final HeldArea AREA = new HeldArea(chunkOf(VERTEX.add(-40.0, 0.0, 24.0)), 2);
    private static final List<Vec3> POSES = List.of(
            VERTEX.add(24.0, 0.0, 24.0), VERTEX.add(26.0, 0.0, 6.0), VERTEX.add(7.0, 0.0, 7.0),
            VERTEX.add(1.5, 0.0, 1.5), VERTEX.add(20.0, 0.0, 20.0), VERTEX.add(14.0, 0.0, 14.4),
            VERTEX.add(-20.0, 0.0, 30.0), VERTEX.add(-7.0, 0.0, 9.0), VERTEX.add(30.0, 0.0, -20.0));

    @Test
    void aTeleportBesideAVertexLeavesTheClientEveryChunk() {
        List<String> faults = new ArrayList<>();
        for (Vec3 from : POSES) {
            for (Vec3 to : POSES) {
                Session session = new Session(from, EVERY_CHUNK);
                session.teleport(to);
                session.grade(from + " to " + to, faults);
            }
        }

        assertEquals(List.of(), faults, () -> faults.size() + " of " + POSES.size() * POSES.size());
    }

    @Test
    void teleportsAndWalksBesideAVertexLeaveTheClientEveryChunk() {
        assertEquals(List.of(), faultsOfRandomMoves(EVERY_CHUNK));
    }

    @Test
    void chunksSentOverSeveralTicksStillReachTheirSeats() {
        assertEquals(List.of(), faultsOfRandomMoves(SLOW_CHUNKS_PER_TICK));
    }

    @Test
    void aForgetNamesEverySeatTheDoorSentAndNoOther() {
        ClientPosition plain = VertexLoopWalk.mirrorAt(PLAYER);
        ClientPosition withArea = VertexLoopWalk.mirrorAt(PLAYER);
        withArea.setHeldAreas(List.of(AREA));
        ClientPosition withCamera = VertexLoopWalk.mirrorAt(PLAYER);
        withCamera.followCamera(CAMERA, Level.OVERWORLD);
        withCamera.setHeldCacheCenter(chunkOf(PLAYER));
        for (ClientPosition mirror : List.of(plain, withArea, withCamera)) {
            TranslationContext context = VertexLoopWalk.contextOf(mirror);
            ChunkPos center = chunkOf(PLAYER);
            ChunkTrackingView.of(center, FORGET_SWEEP_CHUNKS).forEach(pos -> {
                ChunkPos chunk = FOLD.fold(pos);
                assertEquals(seatsOf(context, chunk), context.forgetCandidates(chunk));
            });
        }
    }

    private static List<String> faultsOfRandomMoves(int chunksPerTick) {
        Random random = new Random(SEED);
        Session session = new Session(PLAYER, chunksPerTick);
        List<String> faults = new ArrayList<>();
        for (int move = 0; move < RANDOM_MOVES; move++) {
            if (random.nextBoolean()) {
                session.teleport(VERTEX.add((random.nextDouble() - 0.5) * RANDOM_SPAN_BLOCKS, 0.0,
                        (random.nextDouble() - 0.5) * RANDOM_SPAN_BLOCKS));
            } else {
                session.walk(random.nextDouble() * 2.0 * Math.PI);
            }

            if (chunksPerTick == EVERY_CHUNK || move % 5 == 0) {
                session.settle();
                session.grade("move " + move, faults);
            }
        }

        return faults;
    }

    private static ChunkPos chunkOf(Vec3 point) {
        return new ChunkPos(SectionPos.blockToSectionCoord(point.x), SectionPos.blockToSectionCoord(point.z));
    }

    private static List<ChunkPos> seatsOf(TranslationContext context, ChunkPos chunk) {
        context.seatPass().reset();
        List<ChunkPos> seats = new ArrayList<>(List.of(context.toClient(chunk)));
        int count = context.seatPass().getSeats();
        for (int seat = 1; seat < count; seat++) {
            context.seatPass().answer(seat);
            seats.add(context.toClient(chunk));
        }

        context.seatPass().reset();
        return seats;
    }

    private record PhysicalView(Set<ChunkPos> chunks) implements ChunkTrackingView {
        static PhysicalView around(ChunkPos center) {
            ChunkTrackingView flat = ChunkTrackingView.of(center, VIEW_DISTANCE_CHUNKS);
            Set<ChunkPos> chunks = new LinkedHashSet<>();
            flat.forEach(pos -> {
                ChunkPos chunk = FOLD.foldFrom(center, pos);
                if (flat.contains(FOLD.nearestCopy(center, chunk))) {
                    chunks.add(chunk);
                }
            });
            return new PhysicalView(chunks);
        }

        @Override
        public boolean contains(int chunkX, int chunkZ, boolean includeNeighbors) {
            return this.chunks.contains(new ChunkPos(chunkX, chunkZ));
        }

        @Override
        public void forEach(Consumer<ChunkPos> consumer) {
            this.chunks.forEach(consumer);
        }
    }

    private record Held(ChunkPos seat, ChunkPos chunk) {
    }

    private static final class ClientStorage {
        private final Map<Long, Held> slots = new HashMap<>();
        private ChunkPos center = new ChunkPos(0, 0);

        private static long slotOf(ChunkPos seat) {
            return ChunkPositions.pack(Math.floorMod(ChunkPositions.getX(seat), STORAGE_WIDTH_CHUNKS),
                    Math.floorMod(ChunkPositions.getZ(seat), STORAGE_WIDTH_CHUNKS));
        }

        boolean isInRange(ChunkPos seat) {
            return this.center.getChessboardDistance(seat) <= STORAGE_RADIUS_CHUNKS;
        }

        void load(ChunkPos seat, ChunkPos chunk) {
            if (isInRange(seat)) {
                this.slots.put(slotOf(seat), new Held(seat, chunk));
            }
        }

        void drop(ChunkPos seat) {
            if (isInRange(seat) && getChunk(seat) != null) {
                this.slots.remove(slotOf(seat));
            }
        }

        ChunkPos getChunk(ChunkPos seat) {
            Held held = this.slots.get(slotOf(seat));
            return held != null && held.seat().equals(seat) ? held.chunk() : null;
        }
    }

    private static final class Session {
        private final ClientPosition mirror;
        private final TranslationContext context;
        private final ClientStorage client = new ClientStorage();
        private final Set<ChunkPos> pending = new LinkedHashSet<>();
        private final int chunksPerTick;
        private PhysicalView view = new PhysicalView(Set.of());

        Session(Vec3 at, int chunksPerTick) {
            Vec3 server = FOLD.fold(at);
            this.mirror = VertexLoopWalk.mirrorAt(server);
            this.context = VertexLoopWalk.contextOf(this.mirror);
            this.chunksPerTick = chunksPerTick;
            tick(server);
            settle();
        }

        void teleport(Vec3 to) {
            Vec3 server = FOLD.fold(to);
            VertexLoopWalk.moveMirror(this.mirror, this.mirror.destinationOf(FOLD, server, Set.of()),
                    MirrorWriter.POSITION_PACKET);
            tick(server);
        }

        void walk(double radians) {
            Vec3 step = new Vec3(WALK_STEP_BLOCKS * Math.cos(radians), 0.0, WALK_STEP_BLOCKS * Math.sin(radians));
            for (int count = 0; count < WALK_STEPS; count++) {
                VertexLoopWalk.moveMirror(this.mirror, VertexLoopWalk.mirrorPoint(this.mirror).add(step),
                        MirrorWriter.PLAYER_MOVE);
                tick(serverPoint());
            }
        }

        void settle() {
            while (!this.pending.isEmpty()) {
                tick(serverPoint());
            }
        }

        private Vec3 serverPoint() {
            return FOLD.fold(this.mirror.toServerFrame(FOLD, VertexLoopWalk.mirrorPoint(this.mirror)));
        }

        private void tick(Vec3 server) {
            ChunkPos serverCenter = chunkOf(server);
            ChunkPos nextCenter = this.context.nearestCopy(serverCenter);
            ChunkPos heldCenter = this.mirror.getHeldCacheCenter();
            PhysicalView next = PhysicalView.around(serverCenter);
            if (heldCenter == null) {
                recenter(nextCenter, serverCenter);
            } else if (!nextCenter.equals(heldCenter) || !next.equals(this.view)) {
                int reachChunks = TranslationContext.viewReachChunks(VIEW_DISTANCE_CHUNKS);
                SeatChanges changes = SeatChanges.between(this.mirror, FOLD,
                        new SeatChanges.Around(heldCenter, reachChunks, this.view),
                        new SeatChanges.Around(nextCenter, reachChunks, next));
                changes.leaving().stream().filter(chunk -> !this.pending.contains(chunk)).forEach(this::sendForget);
                changes.reseated().forEach(this::drop);
                recenter(nextCenter, serverCenter);
                this.pending.addAll(changes.reseated());
            }

            next.chunks().stream().filter(chunk -> !this.view.chunks().contains(chunk)).forEach(this.pending::add);
            this.view.chunks().stream().filter(chunk -> !next.chunks().contains(chunk)).forEach(this::drop);
            this.view = next;
            sendPending();
        }

        private void recenter(ChunkPos nextCenter, ChunkPos serverCenter) {
            assertEquals(nextCenter, this.context.toClientCacheCenter(serverCenter));
            this.client.center = nextCenter;
        }

        private void drop(ChunkPos chunk) {
            if (!this.pending.remove(chunk)) {
                sendForget(chunk);
            }
        }

        private void sendForget(ChunkPos chunk) {
            this.context.forgetCandidates(chunk).forEach(this.client::drop);
        }

        private void sendPending() {
            List<ChunkPos> batch = this.pending.stream().limit(this.chunksPerTick).toList();
            for (ChunkPos chunk : batch) {
                seatsOf(this.context, chunk).forEach(seat -> this.client.load(seat, chunk));
                this.pending.remove(chunk);
            }
        }

        void grade(String subject, List<String> faults) {
            Map<ChunkPos, Set<ChunkPos>> wanted = new HashMap<>();
            Map<ChunkPos, ChunkPos> mainSeats = new HashMap<>();
            for (ChunkPos chunk : this.view.chunks()) {
                List<ChunkPos> seats = seatsOf(this.context, chunk);
                mainSeats.put(seats.getFirst(), chunk);
                seats.forEach(seat -> wanted.computeIfAbsent(seat, key -> new HashSet<>()).add(chunk));
            }

            mainSeats.forEach((seat, chunk) -> wanted.put(seat, new HashSet<>(Set.of(chunk))));
            List<String> holes = new ArrayList<>();
            wanted.forEach((seat, chunks) -> {
                if (this.client.isInRange(seat) && !chunks.contains(this.client.getChunk(seat))) {
                    holes.add(seat + " holds " + this.client.getChunk(seat) + ", wanted " + chunks);
                }
            });
            for (Held held : this.client.slots.values()) {
                if (this.client.isInRange(held.seat()) && !wanted.containsKey(held.seat())) {
                    holes.add(held.seat() + " still holds " + held.chunk());
                }
            }

            if (!holes.isEmpty()) {
                faults.add(subject + ": " + holes);
            }
        }
    }
}
