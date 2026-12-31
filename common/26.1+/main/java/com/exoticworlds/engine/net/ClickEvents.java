package com.exoticworlds.engine.net;

import net.minecraft.network.chat.ClickEvent;

public final class ClickEvents {
    public static ClickEvent runningCommand(String command) {
        return new ClickEvent.RunCommand(command);
    }

    private ClickEvents() {
    }
}
