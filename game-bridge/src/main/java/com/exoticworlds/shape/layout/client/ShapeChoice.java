package com.exoticworlds.shape.layout.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.dimension.DimensionShape;
import com.exoticworlds.shape.layout.DimensionMode;

import net.minecraft.network.chat.Component;

record ShapeChoice(@Nullable DimensionMode mode, @Nullable DimensionShape shape) {
    static ShapeChoice of(DimensionMode mode) {
        return new ShapeChoice(mode, null);
    }

    static ShapeChoice of(DimensionShape shape) {
        return new ShapeChoice(null, shape);
    }

    Component getName() {
        return this.shape != null ? this.shape.getStage().mark(this.shape.getName()) : SettingsLines.modeName(this.getModeOrNormal());
    }

    Component getHint(int warningColor) {
        return this.shape != null
                ? this.shape.getStage().explain(this.shape.getHint(), warningColor)
                : SettingsLines.modeHint(this.getModeOrNormal());
    }

    private DimensionMode getModeOrNormal() {
        return this.mode != null ? this.mode : DimensionMode.NORMAL;
    }
}
