package com.exoticworlds.shape.client;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenNavigation {
    public static @Nullable Screen getOpenScreen(Minecraft minecraft) {
        return minecraft.screen;
    }

    public static void open(Minecraft minecraft, @Nullable Screen screen) {
        minecraft.setScreen(screen);
    }

    private ScreenNavigation() {
    }
}
