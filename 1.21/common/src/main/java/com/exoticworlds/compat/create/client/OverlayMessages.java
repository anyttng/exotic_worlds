package com.exoticworlds.compat.create.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

final class OverlayMessages {
    static void show(LocalPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    private OverlayMessages() {
    }
}
