package com.exoticworlds.engine.net;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

final class PayloadTypes {
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> create(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, path));
    }

    private PayloadTypes() {
    }
}
