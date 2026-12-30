package com.exoticworlds.shape.dimension;

import java.util.Locale;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public enum ShapeStage {
    ALPHA,
    BETA,
    STABLE;

    private static final String KEY_PREFIX = LoopSizeLines.CAPTION_KEY + ".shape.stage.";
    private static final String HINT_PREFIX = KEY_PREFIX + "hint.";

    public Component mark(Component shapeName) {
        return this == STABLE ? shapeName : Component.translatable(KEY_PREFIX + this.getKey(), shapeName);
    }

    public Component explain(Component shapeHint, int warningColor) {
        if (this == STABLE) {
            return shapeHint;
        }

        return shapeHint.copy()
                .append(CommonComponents.NEW_LINE)
                .append(Component.translatable(HINT_PREFIX + this.getKey()).withColor(warningColor));
    }

    private String getKey() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
