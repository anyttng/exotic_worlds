package com.exoticworlds.shape.feature.guaranteedstructures.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.ascendiacore.gui.layout.Column;
import com.ascendiacore.gui.theme.Theme;
import com.ascendiacore.gui.widget.label.Label;
import com.ascendiacore.gui.widget.label.model.LabelRole;
import com.ascendiacore.gui.widget.panel.model.FillStyle;
import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.shape.feature.guaranteedstructures.ChosenStructures;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

final class StructureList {
    private static final int GAP_PIXELS = 5;

    private final Column column = new Column();
    private final List<StructureSection> sections;
    private String query = "";

    StructureList(Theme theme, FillStyle fill, List<StructureSection> sections, Supplier<ChosenStructures> chosen,
            Consumer<ChosenStructures> onChange) {
        this.sections = sections;
        this.column.setGapPixels(GAP_PIXELS);
        for (StructureSection section : sections) {
            SectionHeading heading = new SectionHeading(section.title(), fill);
            heading.setVisible(() -> this.isShown(section));
            this.column.add(heading);
            for (StructureSection.Group group : section.groups()) {
                group.title().ifPresent(title -> {
                    Label label = new Label(fill, LabelRole.NORMAL, title.copy().withStyle(ChatFormatting.BOLD));
                    label.setVisible(() -> this.isShown(section, group));
                    this.column.add(label);
                });
                for (StructureSection.Offer offer : group.offers()) {
                    StructureSwitch row = new StructureSwitch(theme.toggleSwitch(), fill, offer.title(),
                            () -> chosen.get().contains(offer.structure()),
                            isOn -> onChange.accept(chosen.get().with(offer.structure(), isOn)));
                    row.setVisible(() -> this.isShown(section, group, offer));
                    this.column.add(row);
                }
            }
        }
    }

    Column getColumn() {
        return this.column;
    }

    void search(String typed) {
        this.query = typed.strip().toLowerCase(Locale.ROOT);
    }

    boolean isEmpty() {
        return this.sections.stream().noneMatch(this::isShown);
    }

    private boolean isShown(StructureSection section) {
        return section.groups().stream().anyMatch(group -> this.isShown(section, group));
    }

    private boolean isShown(StructureSection section, StructureSection.Group group) {
        return group.offers().stream().anyMatch(offer -> this.isShown(section, group, offer));
    }

    private boolean isShown(StructureSection section, StructureSection.Group group, StructureSection.Offer offer) {
        return this.query.isEmpty() || this.isMatching(offer.title()) || this.isMatching(section.title())
                || group.title().filter(this::isMatching).isPresent();
    }

    private boolean isMatching(Component title) {
        return title.getString().toLowerCase(Locale.ROOT).contains(this.query);
    }
}
