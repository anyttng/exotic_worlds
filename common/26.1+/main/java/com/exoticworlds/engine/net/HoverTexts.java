package com.exoticworlds.engine.net;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

public final class HoverTexts {
    public static @Nullable Component textOf(HoverEvent hover) {
        return hover instanceof HoverEvent.ShowText(Component value) ? value : null;
    }

    public static HoverEvent showing(Component text) {
        return new HoverEvent.ShowText(text);
    }

    private HoverTexts() {
    }
}
