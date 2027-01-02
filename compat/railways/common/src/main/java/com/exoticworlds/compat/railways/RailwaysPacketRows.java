package com.exoticworlds.compat.railways;

import java.util.Map;

import com.exoticworlds.compat.railways.PacketBodyMoves.BodyMove;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.net.TranslationContext;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.VarInt;
import net.minecraft.world.phys.Vec3;

final class RailwaysPacketRows {
    private static final String TRACKS_PACKAGE = "com.railwayteam.railways.content.custom_tracks.";
    private static final String PACKETS_PACKAGE = "com.railwayteam.railways.util.packet.";

    static final String CURVE_CASING = TRACKS_PACKAGE + "casing.SlabUseOnCurvePacket";
    static final String CURVE_PICK = TRACKS_PACKAGE + "CurvedTrackPickPacket";
    static final String CURVE_HANDCAR = PACKETS_PACKAGE + "CurvedTrackHandcarPlacementPacket";
    static final String STATION_LIMIT = PACKETS_PACKAGE + "StationLimitPacket";
    static final String SPY_INTERACT = PACKETS_PACKAGE + "SpyConductorInteractPacket";
    static final String COUPLER_INFO = PACKETS_PACKAGE + "TrackCouplerClientInfoPacket";
    static final String CAMERA_MOVE = PACKETS_PACKAGE + "CameraMovePacket";
    static final String OVERRIDABLE_SIGNAL = PACKETS_PACKAGE + "OverridableSignalPacket";

    static final Map<String, BodyMove> TO_SERVER = Map.of(
            CURVE_CASING, RailwaysPacketRows::foldClickedCurve,
            CURVE_PICK, RailwaysPacketRows::foldClickedCurve,
            CURVE_HANDCAR, RailwaysPacketRows::foldCurve,
            STATION_LIMIT, RailwaysPacketRows::foldBlock,
            SPY_INTERACT, RailwaysPacketRows::foldBlock);
    static final Map<String, BodyMove> TO_CLIENT = Map.of(
            CAMERA_MOVE, RailwaysPacketRows::seatCamera,
            COUPLER_INFO, RailwaysPacketRows::seatBlock,
            OVERRIDABLE_SIGNAL, RailwaysPacketRows::seatSignal);

    private static final int CURVE_END_OFFSET = Long.BYTES;
    private static final int CLICKED_BLOCK_OFFSET = 2 * Long.BYTES;
    private static final int CAMERA_Z_OFFSET = 2 * Double.BYTES;
    private static final int HAS_SIGNAL_OFFSET = Long.BYTES;
    private static final int SIGNAL_OFFSET = HAS_SIGNAL_OFFSET + Byte.BYTES;

    private static void foldBlock(ByteBuf packet, int offset, TranslationContext context) {
        write(packet, offset, context.toServer(read(packet, offset)));
    }

    private static void foldCurve(ByteBuf packet, int offset, TranslationContext context) {
        foldBlock(packet, offset, context);
        foldBlock(packet, offset + CURVE_END_OFFSET, context);
    }

    private static void foldClickedCurve(ByteBuf packet, int offset, TranslationContext context) {
        DeckTransformation trackMove = context.toServerMove(Vec3.atCenterOf(read(packet, offset)));
        int clickedBlockOffset = offset + CLICKED_BLOCK_OFFSET;
        write(packet, clickedBlockOffset, trackMove.apply(read(packet, clickedBlockOffset)));
        foldCurve(packet, offset, context);
    }

    private static void seatBlock(ByteBuf packet, int offset, TranslationContext context) {
        write(packet, offset, context.toClient(read(packet, offset)));
    }

    private static void seatCamera(ByteBuf packet, int offset, TranslationContext context) {
        ByteBuf body = packet.slice().readerIndex(offset);
        VarInt.read(body);
        int xOffset = body.readerIndex();
        int zOffset = xOffset + CAMERA_Z_OFFSET;
        Vec3 seated = context.toClient(new Vec3(body.readDouble(), body.readDouble(), body.readDouble()));
        packet.setDouble(xOffset, seated.x);
        packet.setDouble(zOffset, seated.z);
    }

    private static void seatSignal(ByteBuf packet, int offset, TranslationContext context) {
        seatBlock(packet, offset, context);
        if (packet.getBoolean(offset + HAS_SIGNAL_OFFSET)) {
            int signalOffset = offset + SIGNAL_OFFSET;
            write(packet, signalOffset, context.clientPosition()
                    .nearestCopy(context.fold(), read(packet, offset), read(packet, signalOffset)));
        }
    }

    private static BlockPos read(ByteBuf packet, int offset) {
        return BlockPos.of(packet.getLong(offset));
    }

    private static void write(ByteBuf packet, int offset, BlockPos pos) {
        packet.setLong(offset, pos.asLong());
    }

    private RailwaysPacketRows() {
    }
}
