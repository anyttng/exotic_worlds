package com.exoticworlds.engine.net;

import org.slf4j.Logger;

import com.exoticworlds.engine.LogRateGates;
import com.mojang.logging.LogUtils;

import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;

record TranslationWarnings(LogRateGates gates, Object dimensionId) {
    private static final Logger LOGGER = LogUtils.getLogger();

    private enum Warning {
        CHUNK_FAR_FROM_ANCHOR,
        COORD_FAR_FROM_ANCHOR_X,
        COORD_FAR_FROM_ANCHOR_Z;

        static Warning getCoord(Direction.Axis axis) {
            return switch (axis) {
                case X -> COORD_FAR_FROM_ANCHOR_X;
                case Z -> COORD_FAR_FROM_ANCHOR_Z;
                case Y -> throw new IllegalArgumentException("A packet's reach is never guarded on the Y axis");
            };
        }
    }

    void warnChunkFarFromAnchor(String subject, ChunkPos serverPos, ChunkPos clientPos, ChunkPos anchor,
            int viewReachChunks) {
        if (!this.gates.tryPass(Warning.CHUNK_FAR_FROM_ANCHOR)) {
            return;
        }

        LOGGER.warn("{} lands farther from the client anchor than the view reaches in {}:"
                        + " server {} translated to client {} around anchor {}, view reach {} chunks",
                subject, this.dimensionId, serverPos, clientPos, anchor, viewReachChunks);
    }

    void warnCoordFarFromAnchor(PacketReach reach, Direction.Axis axis, double serverValue, double clientValue,
            double anchor) {
        if (!this.gates.tryPass(Warning.getCoord(axis))) {
            return;
        }

        LOGGER.warn("A {} packet's {} lands farther from the client anchor than it can reach in {}:"
                        + " server {} translated to client {} around anchor {}, reach {} blocks, slack {} blocks",
                reach.kind(), axis.getName(), this.dimensionId, serverValue, clientValue, anchor,
                reach.blocks(), reach.slackBlocks());
    }
}
