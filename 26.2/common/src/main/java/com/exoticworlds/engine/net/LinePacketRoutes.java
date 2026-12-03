package com.exoticworlds.engine.net;

import java.util.Map;
import java.util.function.BiFunction;

import net.minecraft.network.protocol.Packet;

final class LinePacketRoutes {
    static final Map<Class<?>, BiFunction<Packet<?>, TranslationContext, Packet<?>>> CLIENTBOUND = Map.of();

    private LinePacketRoutes() {
    }
}
