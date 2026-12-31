package com.exoticworlds.shape.feature.guaranteedstructures.client;

import java.util.List;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.ascendiacore.client.gui.bridge.ComponentTree;
import com.ascendiacore.gui.layout.Column;
import com.ascendiacore.gui.layout.Row;
import com.ascendiacore.gui.layout.model.Length;
import com.ascendiacore.gui.theme.Theme;
import com.ascendiacore.gui.theme.Themes;
import com.ascendiacore.gui.widget.button.Button;
import com.ascendiacore.gui.widget.heading.Heading;
import com.ascendiacore.gui.widget.label.Label;
import com.ascendiacore.gui.widget.label.model.LabelRole;
import com.ascendiacore.gui.widget.label.model.TextAlign;
import com.ascendiacore.gui.widget.panel.model.FillKind;
import com.ascendiacore.gui.widget.panel.model.FillStyle;
import com.ascendiacore.gui.widget.scrollarea.ScrollArea;
import com.ascendiacore.gui.widget.textfield.TextField;
import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.shape.client.ScreenNavigation;
import com.exoticworlds.shape.feature.guaranteedstructures.ChosenStructures;
import com.exoticworlds.shape.feature.guaranteedstructures.GuaranteedStructures;
import com.uber.nullaway.annotations.Initializer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class GuaranteedStructuresScreen extends Screen {
    private static final String TITLE_KEY = GuaranteedStructures.CAPTION_KEY + ".title";
    private static final Component SEARCH = Component.translatable(GuaranteedStructures.CAPTION_KEY + ".search");
    private static final Component NOTE = Component.translatable(GuaranteedStructures.CAPTION_KEY + ".note");
    private static final Component NOTHING_FOUND =
            Component.translatable(GuaranteedStructures.CAPTION_KEY + ".nothing_found");
    private static final int CONTENT_WIDTH_PIXELS = 328;
    private static final int SIDE_MARGIN_PIXELS = 10;
    private static final int BODY_GAP_PIXELS = 6;
    private static final int FOOTER_GAP_PIXELS = 8;
    private static final int FOOTER_BUTTON_WIDTH_PIXELS = 150;

    private final @Nullable Screen parent;
    private final List<StructureSection> sections;
    private final Consumer<ChosenStructures> onDone;
    private ChosenStructures chosen;
    private HeaderAndFooterLayout frame;
    private ComponentTree contents;
    private @Nullable Roots roots;

    private record Roots(Column header, Column body, Row footer) {
    }

    GuaranteedStructuresScreen(@Nullable Screen parent, Component dimension, List<StructureSection> sections,
            ChosenStructures chosen, Consumer<ChosenStructures> onDone) {
        super(Component.translatable(TITLE_KEY, dimension));
        this.parent = parent;
        this.sections = List.copyOf(sections);
        this.chosen = chosen;
        this.onDone = onDone;
    }

    @Override
    @Initializer
    protected void init() {
        Roots built = this.roots != null ? this.roots : this.buildRoots();
        this.roots = built;
        this.frame = new HeaderAndFooterLayout(this);
        this.frame.addToHeader(new ComponentTree(built.header()));
        this.contents = this.frame.addToContents(new ComponentTree(built.body()));
        this.frame.addToFooter(new ComponentTree(built.footer()));
        this.frame.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        this.contents.setSize(Math.min(CONTENT_WIDTH_PIXELS, this.width - 2 * SIDE_MARGIN_PIXELS),
                this.frame.getContentHeight());
        this.frame.arrangeElements();
    }

    @Override
    public void onClose() {
        ScreenNavigation.open(Minecraft.getInstance(), this.parent);
    }

    private Roots buildRoots() {
        Theme theme = Themes.get(Themes.VANILLA);
        FillStyle fill = theme.panel().fills().getFill(FillKind.PARCHMENT);
        Column header = new Column();
        header.add(Heading.of(fill, this.getTitle()));
        return new Roots(header, this.body(theme, fill), this.footer(theme));
    }

    private Column body(Theme theme, FillStyle fill) {
        StructureList list = new StructureList(theme, fill, this.sections, () -> this.chosen,
                changed -> this.chosen = changed);
        TextField search = new TextField(theme.textField(), list::search);
        search.setPlaceholder(SEARCH);
        Label nothingFound = new Label(fill, LabelRole.MUTED, NOTHING_FOUND);
        nothingFound.setAlign(TextAlign.CENTER);
        nothingFound.setVisible(list::isEmpty);

        Column body = new Column();
        body.setGapPixels(BODY_GAP_PIXELS);
        body.add(search);
        body.add(new Label(fill, LabelRole.MUTED, NOTE));
        body.add(nothingFound);
        body.add(new ScrollArea(theme.scrollbar(), list.getColumn()), Length.fill());
        return body;
    }

    private Row footer(Theme theme) {
        Row footer = new Row();
        footer.setGapPixels(FOOTER_GAP_PIXELS);
        footer.add(Button.text(theme.button(), CommonComponents.GUI_DONE, this::commit),
                Length.fixed(FOOTER_BUTTON_WIDTH_PIXELS));
        footer.add(Button.text(theme.button(), CommonComponents.GUI_CANCEL, this::onClose),
                Length.fixed(FOOTER_BUTTON_WIDTH_PIXELS));
        return footer;
    }

    private void commit() {
        this.onDone.accept(this.chosen);
        this.onClose();
    }
}
