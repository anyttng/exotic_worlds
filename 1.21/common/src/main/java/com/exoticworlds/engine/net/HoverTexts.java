package com.exoticworlds.engine.net;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

public final class HoverTexts {
    public static @Nullable Component textOf(HoverEvent hover) {
        return hover.getValue(HoverEvent.Action.SHOW_TEXT);
    }

    public static HoverEvent showing(Component text) {
        return new HoverEvent(HoverEvent.Action.SHOW_TEXT, text);
    }

    private HoverTexts() {
    }
}
