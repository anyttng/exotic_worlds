package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.seam.VertexLoopWalk.FOLD;
import static com.exoticworlds.engine.seam.VertexLoopWalk.VERTEX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientSeats;
import com.exoticworlds.engine.seam.HeldArea;
import com.exoticworlds.engine.seam.MirrorWriter;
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
    private static final int SETTLE_TICKS_LIMIT = 100;
    private static final long SEED = 11L;
    private static final int RANDOM_MOVES = 150;
    private static final double RANDOM_SPAN_BLOCKS = 96.0;
    private static final int WALK_STEPS = 8;
    private static final double WALK_STEP_BLOCKS = 4.0;
    private static final int FORGET_SWEEP_CHUNKS = 8;
    private static final double LOOP_RADIUS_BLOCKS = 20.0;
    private static final int LOOP_FIRST_DEGREES = 45;
    private static final int LOOP_STEP_DEGREES = 5;
    private static final int LOOP_DEGREES = 720;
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
    void aWalkAroundAVertexSendsOnlyThePlacesWhoseGroundChanges() {
        Session session = new Session(loopPoint(LOOP_FIRST_DEGREES), SLOW_CHUNKS_PER_TICK);
        session.faults.clear();
        for (int degrees = LOOP_STEP_DEGREES; degrees <= LOOP_DEGREES; degrees += LOOP_STEP_DEGREES) {
            session.walkTo(loopPoint(LOOP_FIRST_DEGREES + degrees));
        }

        session.settle();
        session.grade("the end of the walk", session.faults);
        assertEquals(List.of(), session.faults);
        assertTrue(session.replacedCount > 0, "no place changed its ground on the way");
    }

    private static Vec3 loopPoint(int degrees) {
        double radians = Math.toRadians(degrees);
        return VERTEX.add(LOOP_RADIUS_BLOCKS * Math.cos(radians), 0.0, LOOP_RADIUS_BLOCKS * Math.sin(radians));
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

    private record Held(ChunkPos seat, ChunkPos chunk, Object orientation) {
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

        void load(Held next) {
            if (isInRange(next.seat())) {
                this.slots.put(slotOf(next.seat()), next);
            }
        }

        void drop(ChunkPos seat) {
            if (isInRange(seat) && getChunk(seat) != null) {
                this.slots.remove(slotOf(seat));
            }
        }

        Held getHeld(ChunkPos seat) {
            Held held = this.slots.get(slotOf(seat));
            return held != null && held.seat().equals(seat) ? held : null;
        }

        ChunkPos getChunk(ChunkPos seat) {
            Held held = getHeld(seat);
            return held == null ? null : held.chunk();
        }
    }

    private static final class Session {
        private final ClientPosition mirror;
        private final TranslationContext context;
        private final ClientStorage client = new ClientStorage();
        private final Set<ChunkPos> pending = new LinkedHashSet<>();
        private final List<String> faults = new ArrayList<>();
        private final int chunksPerTick;
        private final List<ChunkPos> forgotten = new ArrayList<>();
        private int replacedCount;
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
                walkTo(VertexLoopWalk.mirrorPoint(this.mirror).add(step));
            }
        }

        void walkTo(Vec3 client) {
            VertexLoopWalk.moveMirror(this.mirror, client, MirrorWriter.PLAYER_MOVE);
            tick(serverPoint());
        }

        void settle() {
            for (int count = 0; !this.pending.isEmpty() || seats().hasWaiting(); count++) {
                assertTrue(count < SETTLE_TICKS_LIMIT, "chunks keep waiting while the player stands");
                tick(serverPoint());
            }
        }

        private Vec3 serverPoint() {
            return FOLD.fold(this.mirror.toServerFrame(FOLD, VertexLoopWalk.mirrorPoint(this.mirror)));
        }

        private ClientSeats seats() {
            return this.mirror.getSeats();
        }

        private void tick(Vec3 server) {
            ChunkPos serverCenter = chunkOf(server);
            PhysicalView next = PhysicalView.around(serverCenter);
            seats().reseat(this.mirror, FOLD,
                            SeatSync.aroundOf(this.mirror, FOLD, serverCenter, VIEW_DISTANCE_CHUNKS, next))
                    .forEach((chunk, leaving) -> {
                        Object packet = new Object();
                        seats().address(packet, leaving);
                        sendForget(packet, chunk);
                    });
            ChunkPos nextCenter = this.context.nearestCopy(serverCenter);
            if (!nextCenter.equals(this.mirror.getHeldCacheCenter())) {
                assertEquals(nextCenter, this.context.toClientCacheCenter(serverCenter));
                this.client.center = nextCenter;
            }

            next.chunks().stream().filter(chunk -> !this.view.chunks().contains(chunk)).forEach(this.pending::add);
            this.view.chunks().stream().filter(chunk -> !next.chunks().contains(chunk)).forEach(this::drop);
            this.view = next;
            sendBatch();
            gradeUpdates();
            if (this.client.getHeld(nextCenter) == null) {
                this.faults.add("no ground under the player at " + nextCenter);
            }
        }

        private void drop(ChunkPos chunk) {
            if (!this.pending.remove(chunk)) {
                sendForget(new Object(), chunk);
            }
        }

        private void sendForget(Object packet, ChunkPos chunk) {
            for (ChunkPos seat : this.context.forgetSeats(packet, chunk)) {
                this.client.drop(seat);
                this.forgotten.add(seat);
            }
        }

        private void sendBatch() {
            Set<ChunkPos> batch = new LinkedHashSet<>(seats().getWaiting());
            batch.removeAll(this.pending);
            batch.addAll(this.pending);
            batch.stream().limit(this.chunksPerTick).toList().forEach(chunk -> {
                Object packet = new Object();
                seats().addressToMissing(packet, chunk);
                for (DeckTransformation move : seats().sendingMoves(packet, chunk)) {
                    load(new Held(move.apply(chunk), chunk, move.getOrientation()));
                    seats().stand(chunk, move);
                }

                this.pending.remove(chunk);
            });
        }

        private void load(Held next) {
            Held held = this.client.getHeld(next.seat());
            if (next.equals(held)) {
                this.faults.add(next + " sent again");
            } else if (held != null) {
                this.replacedCount++;
            }

            this.client.load(next);
        }

        private void gradeUpdates() {
            Set<ChunkPos> wanted = new HashSet<>();
            for (ChunkPos chunk : this.view.chunks()) {
                wanted.addAll(this.context.forgetCandidates(chunk));
                for (DeckTransformation move : seats().standingMoves(chunk)) {
                    Held target = new Held(move.apply(chunk), chunk, move.getOrientation());
                    if (this.client.isInRange(target.seat()) && !target.equals(this.client.getHeld(target.seat()))) {
                        this.faults.add("an update of " + target + " lands on " + this.client.getHeld(target.seat()));
                    }
                }
            }

            this.forgotten.stream().filter(wanted::contains)
                    .forEach(seat -> this.faults.add(seat + " forgotten though ground is wanted there"));
            this.forgotten.clear();
        }

        void grade(String subject, List<String> faults) {
            Map<ChunkPos, Set<ChunkPos>> wanted = new HashMap<>();
            Map<ChunkPos, Set<ChunkPos>> mainSeats = new HashMap<>();
            for (ChunkPos chunk : this.view.chunks()) {
                List<ChunkPos> seats = this.context.forgetCandidates(chunk);
                mainSeats.computeIfAbsent(seats.getFirst(), key -> new HashSet<>()).add(chunk);
                seats.forEach(seat -> wanted.computeIfAbsent(seat, key -> new HashSet<>()).add(chunk));
            }

            wanted.putAll(mainSeats);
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
