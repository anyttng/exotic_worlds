package com.exoticworlds.compat.railways;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.exoticworlds.compat.CompatFoldFixture;
import com.exoticworlds.compat.railways.PacketBodyMoves.BodyMove;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.net.TranslationContext;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.VarInt;

class PacketBodyMovesTest {
    private static final int MOVED_INDEX = 200;
    private static final int OTHER_INDEX = 3;
    private static final int VIEW_DISTANCE_CHUNKS = 6;
    private static final int WIDTH = CompatFoldFixture.WORLD_BLOCKS;
    private static final int CONDUCTOR_ID = 300;
    private static final int TAIL = 0x5A17;
    private static final List<WorldFold> FOLDS = List.of(CompatFoldFixture.PER_AXIS, CompatFoldFixture.SKEWED,
            CompatFoldFixture.CYLINDER);

    private static final BlockPos TRACK = new BlockPos(250, 64, 10);
    private static final BlockPos CURVE_END = new BlockPos(-250, 65, 20);
    private static final BlockPos CLICKED = new BlockPos(258, 64, 12);

    private static final class MovedPacket {
    }

    private static final class OtherPacket {
    }

    private static PacketBodyMoves movesOf(Map<String, BodyMove> rows, String row) {
        Object2IntMap<Class<?>> indexes = new Object2IntOpenHashMap<>();
        indexes.put(MovedPacket.class, MOVED_INDEX);
        indexes.put(OtherPacket.class, OTHER_INDEX);
        return new PacketBodyMoves(Map.of(MovedPacket.class.getName(), rows.get(row)), indexes);
    }

    private static ByteBuf packet(int index, BlockPos... positions) {
        ByteBuf packet = Unpooled.buffer();
        VarInt.write(packet, index);
        for (BlockPos pos : positions) {
            packet.writeLong(pos.asLong());
        }

        return packet.writeInt(TAIL);
    }

    private static ByteBuf signal(BlockPos display, BlockPos signal) {
        ByteBuf packet = Unpooled.buffer();
        VarInt.write(packet, MOVED_INDEX);
        return packet.writeLong(display.asLong()).writeBoolean(true).writeLong(signal.asLong()).writeInt(TAIL);
    }

    private static ByteBuf camera(double x) {
        ByteBuf packet = Unpooled.buffer();
        VarInt.write(packet, MOVED_INDEX);
        VarInt.write(packet, CONDUCTOR_ID);
        return packet.writeDouble(x).writeDouble(TRACK.getY()).writeDouble(TRACK.getZ()).writeInt(TAIL);
    }

    private static TranslationContext contextAt(WorldFold fold, double x) {
        return RailwaysContexts.anchoredAt(fold, x, VIEW_DISTANCE_CHUNKS);
    }

    private static void assertMoved(ByteBuf expected, ByteBuf sent, PacketBodyMoves moves, TranslationContext context) {
        ByteBuf before = sent.copy();
        ByteBuf moved = moves.apply(sent, context);

        assertNotSame(sent, moved);
        assertEquals(before, sent, "the packet other players share stays as it was sent");
        assertEquals(ByteBufUtil.hexDump(expected), ByteBufUtil.hexDump(moved), "in " + context.fold());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, -1, 2})
    void aCurveClickedInALappedCopyReachesTheServerAsTheTrackAndTheEndItIsKeyedBy(int laps) {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_SERVER, RailwaysPacketRows.CURVE_CASING);
        int shift = laps * WIDTH;
        for (WorldFold fold : FOLDS) {
            assertMoved(packet(MOVED_INDEX, TRACK, CURVE_END, CLICKED),
                    packet(MOVED_INDEX, TRACK.offset(shift, 0, 0), CURVE_END.offset(shift, 0, 0),
                            CLICKED.offset(shift, 0, 0)),
                    moves, contextAt(fold, shift));
        }
    }

    @Test
    void aHandcarPlacedInALappedCopyReachesTheServerAsTheTrackAndTheEndItIsKeyedBy() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_SERVER, RailwaysPacketRows.CURVE_HANDCAR);
        for (WorldFold fold : FOLDS) {
            assertMoved(packet(MOVED_INDEX, TRACK, CURVE_END),
                    packet(MOVED_INDEX, TRACK.offset(WIDTH, 0, 0), CURVE_END.offset(WIDTH, 0, 0)),
                    moves, contextAt(fold, WIDTH));
        }
    }

    @Test
    void aStationsLimitReachesTheServersStation() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_SERVER, RailwaysPacketRows.STATION_LIMIT);
        for (WorldFold fold : FOLDS) {
            assertMoved(packet(MOVED_INDEX, TRACK), packet(MOVED_INDEX, TRACK.offset(WIDTH, 0, 0)), moves,
                    contextAt(fold, WIDTH));
        }
    }

    @Test
    void aCouplersDisplayReachesTheCopyTheClientHolds() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_CLIENT, RailwaysPacketRows.COUPLER_INFO);
        for (WorldFold fold : FOLDS) {
            assertMoved(packet(MOVED_INDEX, TRACK.offset(WIDTH, 0, 0)), packet(MOVED_INDEX, TRACK), moves,
                    contextAt(fold, TRACK.getX() + WIDTH));
        }
    }

    @Test
    void aPossessedConductorIsMovedToTheCopyTheClientHolds() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_CLIENT, RailwaysPacketRows.CAMERA_MOVE);
        for (WorldFold fold : FOLDS) {
            assertMoved(camera(TRACK.getX() + WIDTH), camera(TRACK.getX()), moves,
                    contextAt(fold, TRACK.getX() + WIDTH));
        }
    }

    @Test
    void aSignalAcrossTheSeamIsSeatedBesideItsDisplay() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_CLIENT, RailwaysPacketRows.OVERRIDABLE_SIGNAL);
        for (WorldFold fold : List.of(CompatFoldFixture.PER_AXIS, CompatFoldFixture.CYLINDER)) {
            assertMoved(signal(TRACK, CURVE_END.offset(WIDTH, 0, 0)), signal(TRACK, CURVE_END), moves,
                    contextAt(fold, TRACK.getX()));
        }
    }

    @Test
    void aPacketWithNoRowAndOneAlreadyInPlaceComeBackAsTheyWere() {
        PacketBodyMoves moves = movesOf(RailwaysPacketRows.TO_SERVER, RailwaysPacketRows.CURVE_CASING);
        TranslationContext context = contextAt(CompatFoldFixture.PER_AXIS, 0.0);
        ByteBuf other = packet(OTHER_INDEX, TRACK.offset(WIDTH, 0, 0));
        ByteBuf inPlace = packet(MOVED_INDEX, TRACK, CURVE_END, TRACK);

        assertSame(other, moves.apply(other, context));
        assertSame(inPlace, moves.apply(inPlace, context));
    }

    @ParameterizedTest
    @ValueSource(strings = {RailwaysPacketRows.CURVE_CASING, RailwaysPacketRows.CURVE_HANDCAR,
            RailwaysPacketRows.STATION_LIMIT, RailwaysPacketRows.SPY_INTERACT, RailwaysPacketRows.COUPLER_INFO,
            RailwaysPacketRows.OVERRIDABLE_SIGNAL, RailwaysPacketRows.CAMERA_MOVE})
    void everyRowTheBuildShipsNamesAClassOfIt(String row) {
        assertDoesNotThrow(() -> Class.forName(row, false, PacketBodyMovesTest.class.getClassLoader()));
    }
}
