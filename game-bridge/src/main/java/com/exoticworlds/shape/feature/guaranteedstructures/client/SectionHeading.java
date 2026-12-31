package com.exoticworlds.shape.feature.guaranteedstructures.client;

import com.ascendiacore.gui.base.component.GuiComponent;
import com.ascendiacore.gui.base.draw.Canvas;
import com.ascendiacore.gui.base.draw.TextMetrics;
import com.ascendiacore.gui.base.geometry.Size;
import com.ascendiacore.gui.widget.panel.model.FillStyle;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

final class SectionHeading extends GuiComponent {
    private static final int HEIGHT_PIXELS = 15;
    private static final int LINE_HEIGHT_PIXELS = 9;
    private static final int TITLE_MARGIN_PIXELS = 6;
    private static final int RULE_HEIGHT_PIXELS = 1;
    private static final int RULE_COLOR = 0xFF5A5A5A;

    private final Component title;
    private final FillStyle fill;

    SectionHeading(Component title, FillStyle fill) {
        this.title = title.copy().withStyle(ChatFormatting.BOLD, ChatFormatting.YELLOW);
        this.fill = fill;
    }

    @Override
    public boolean isInteractive() {
        return false;
    }

    @Override
    public Component getNarration() {
        return this.title;
    }

    @Override
    public Size naturalSize(TextMetrics metrics) {
        return new Size(metrics.textWidthPixels(this.title), HEIGHT_PIXELS);
    }

    @Override
    protected void drawContent(Canvas canvas) {
        int titleWidthPixels = canvas.textWidthPixels(this.title);
        int titleLeft = getX() + (getWidthPixels() - titleWidthPixels) / 2;
        int titleRight = titleLeft + titleWidthPixels;
        int ruleTop = getY() + HEIGHT_PIXELS / 2;
        int ruleWidthPixels = Math.max(0, titleLeft - TITLE_MARGIN_PIXELS - getX());
        canvas.fill(getX(), ruleTop, ruleWidthPixels, RULE_HEIGHT_PIXELS, RULE_COLOR);
        canvas.fill(titleRight + TITLE_MARGIN_PIXELS, ruleTop, ruleWidthPixels, RULE_HEIGHT_PIXELS, RULE_COLOR);
        canvas.text(this.title, titleLeft, getY() + (HEIGHT_PIXELS - LINE_HEIGHT_PIXELS) / 2 + 1, this.fill.ink(),
                this.fill.hasInkShadow());
    }
}
