package com.exoticworlds.engine.seam;

import com.exoticworlds.core.fold.WorldFold;

public enum MirrorWriter {
    PLAYER_MOVE("player_move", Frame.CLIENT_MOVE),
    PLAYER_TURN("player_turn", Frame.SERVER),
    VEHICLE_MOVE("vehicle_move", Frame.CLIENT_MOVE),
    PASSENGER("passenger", Frame.SERVER),
    POSITION_PACKET("position_packet", Frame.CLIENT_SEAT);

    private enum Frame {
        SERVER,
        CLIENT_MOVE,
        CLIENT_SEAT
    }

    private final String key;
    private final Frame frame;

    MirrorWriter(String key, Frame frame) {
        this.key = key;
        this.frame = frame;
    }

    public String getKey() {
        return key;
    }

    public boolean isSeatingNeeded(WorldFold fold) {
        return switch (this.frame) {
            case SERVER -> true;
            case CLIENT_MOVE -> fold.isPreservingLocalIndices();
            case CLIENT_SEAT -> false;
        };
    }
}
