package com.exoticworlds.engine.net;

import java.util.Map;
import java.util.function.BiConsumer;

import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;

public final class PacketCopyCarriers {
    private static final StartupRegistry<Class<?>, BiConsumer<Object, Object>> CARRIERS =
            new StartupRegistry<>("Packet copy carriers");

    public static <H> void register(Class<H> holderType, BiConsumer<H, H> carrier) {
        CARRIERS.register(holderType,
                (source, copy) -> carrier.accept(holderType.cast(source), holderType.cast(copy)));
    }

    static void carryAttachedState(Packet<?> source, Packet<?> translated) {
        Map<Class<?>, BiConsumer<Object, Object>> carriers = CARRIERS.getEntries();
        if (translated == source || carriers.isEmpty()) {
            return;
        }

        if (translated instanceof ClientboundBundlePacket copies && !(source instanceof ClientboundBundlePacket)) {
            for (Packet<?> copy : copies.subPackets()) {
                if (copy != source) {
                    carryOnto(carriers, source, copy);
                }
            }

            return;
        }

        carryOnto(carriers, source, translated);
    }

    private static void carryOnto(Map<Class<?>, BiConsumer<Object, Object>> carriers, Packet<?> source,
            Packet<?> copy) {
        for (Map.Entry<Class<?>, BiConsumer<Object, Object>> entry : carriers.entrySet()) {
            Class<?> holderType = entry.getKey();
            if (holderType.isInstance(source) && holderType.isInstance(copy)) {
                entry.getValue().accept(source, copy);
            }
        }
    }

    private PacketCopyCarriers() {
    }
}
