package com.exoticworlds.engine.net;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;

public final class EmptiedPackets {
    public static boolean isEmptied(Packet<?> sent, Packet<?> translated) {
        return translated != sent && translated instanceof ClientboundBundlePacket bundle
                && !bundle.subPackets().iterator().hasNext();
    }

    private EmptiedPackets() {
    }
}
