package com.exoticworlds.engine.net;

import java.util.function.Supplier;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;

import net.fabricmc.fabric.impl.screenhandler.Networking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class OpenMenuTranslation {
    private static final ModPresence GATE = ModPresence.gate(LogUtils.getLogger(),
                    "[ew/menu-api-compat] gate open_screen_present")
            .probing("net/fabricmc/fabric/impl/screenhandler/Networking$OpenScreenPayload.class")
            .build();

    public static void register() {
        if (GATE.isAdmitted()) {
            Rewriter.register();
        }
    }

    private static final class Rewriter {
        static void register() {
            PacketTranslator.registerClientboundPayloadRewriter(
                    Networking.OpenScreenPayload.class, Rewriter::toClient);
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private static CustomPacketPayload toClient(Networking.OpenScreenPayload payload, TranslationContext context) {
            Object data = payload.data();
            if (data == null) {
                return payload;
            }

            Object clientData = FoldedValue.toward(context, mirrorAnchor(context), data);
            return clientData == data ? payload
                    : new Networking.OpenScreenPayload(payload.identifier(), payload.syncId(),
                            payload.title(), payload.innerCodec(), clientData);
        }

        private static Supplier<Vec3> mirrorAnchor(TranslationContext context) {
            return () -> context.clientPosition().anchor(0.0);
        }

        private Rewriter() {
        }
    }

    private OpenMenuTranslation() {
    }
}
