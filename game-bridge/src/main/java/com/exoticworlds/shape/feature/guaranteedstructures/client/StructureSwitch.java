package com.exoticworlds.shape.feature.guaranteedstructures.client;

import java.util.function.Consumer;

import com.ascendiacore.gui.base.component.GuiComponent;
import com.ascendiacore.gui.base.draw.Canvas;
import com.ascendiacore.gui.base.draw.TextFit;
import com.ascendiacore.gui.base.draw.TextMetrics;
import com.ascendiacore.gui.base.geometry.Size;
import com.ascendiacore.gui.base.input.KeyInput;
import com.ascendiacore.gui.base.input.PointerInput;
import com.ascendiacore.gui.base.property.Property;
import com.ascendiacore.gui.widget.panel.model.FillStyle;
import com.ascendiacore.gui.widget.toggleswitch.model.ToggleSwitchStyle;

import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class StructureSwitch extends GuiComponent {
    private static final int INDENT_PIXELS = 8;
    private static final int TRACK_WIDTH_PIXELS = 20;
    private static final int TRACK_HEIGHT_PIXELS = 10;
    private static final int LABEL_GAP_PIXELS = 4;

    private final ToggleSwitchStyle style;
    private final FillStyle fill;
    private final Component title;
    private final Property<Boolean> switchedOn;
    private final Consumer<Boolean> onToggle;

    StructureSwitch(ToggleSwitchStyle style, FillStyle fill, Component title, Property<Boolean> switchedOn,
            Consumer<Boolean> onToggle) {
        this.style = style;
        this.fill = fill;
        this.title = title;
        this.switchedOn = switchedOn;
        this.onToggle = onToggle;
    }

    @Override
    public Component getNarration() {
        return CommonComponents.optionStatus(this.title, this.switchedOn.get());
    }

    @Override
    public Size naturalSize(TextMetrics metrics) {
        return new Size(INDENT_PIXELS + metrics.textWidthPixels(this.title) + LABEL_GAP_PIXELS + TRACK_WIDTH_PIXELS,
                TRACK_HEIGHT_PIXELS);
    }

    @Override
    protected void drawContent(Canvas canvas) {
        int roomPixels = getWidthPixels() - INDENT_PIXELS - LABEL_GAP_PIXELS - TRACK_WIDTH_PIXELS;
        canvas.text(TextFit.fit(this.title, roomPixels, canvas), getX() + INDENT_PIXELS, getY() + 1, this.fill.ink(),
                this.fill.hasInkShadow());
        canvas.sprite(getSprite(), getX() + getWidthPixels() - TRACK_WIDTH_PIXELS, getY(), TRACK_WIDTH_PIXELS,
                TRACK_HEIGHT_PIXELS);
    }

    @Override
    protected void onPress(PointerInput input) {
        toggle();
    }

    @Override
    protected boolean tryHandleKey(KeyInput input) {
        if (!input.isSelection()) {
            return false;
        }

        toggle();
        return true;
    }

    private void toggle() {
        playClick();
        this.onToggle.accept(!this.switchedOn.get());
    }

    private String getSprite() {
        boolean isHighlighted = isHovered() || isFocused();
        if (this.switchedOn.get()) {
            return isHighlighted ? this.style.onHover() : this.style.on();
        }

        return isHighlighted ? this.style.offHover() : this.style.off();
    }
}
