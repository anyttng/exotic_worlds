package com.exoticworlds.engine.net;

import net.minecraft.network.chat.ClickEvent;

public final class ClickEvents {
    public static ClickEvent runningCommand(String command) {
        return new ClickEvent(ClickEvent.Action.RUN_COMMAND, command);
    }

    private ClickEvents() {
    }
}
