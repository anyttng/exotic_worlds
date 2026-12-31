package com.exoticworlds.shape.feature.guaranteedstructures.client;

import java.util.List;

import com.ascendiacore.gui.base.property.Value;
import com.ascendiacore.gui.widget.button.Button;
import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.shape.client.ScreenNavigation;
import com.exoticworlds.shape.feature.client.FeaturePanel;
import com.exoticworlds.shape.feature.client.FeatureView;
import com.exoticworlds.shape.feature.client.FeatureViews;
import com.exoticworlds.shape.feature.guaranteedstructures.ChosenStructures;
import com.exoticworlds.shape.feature.guaranteedstructures.GuaranteedStructures;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class GuaranteedStructuresView implements FeatureView<ChosenStructures> {
    private static final Component CAPTION = Component.translatable(GuaranteedStructures.CAPTION_KEY);
    private static final Component HINT = Component.translatable(GuaranteedStructures.CAPTION_KEY + ".hint");
    private static final Component NONE_CHOSEN = Component.translatable(GuaranteedStructures.CAPTION_KEY + ".none");

    public static void register() {
        FeatureViews.register(GuaranteedStructures.FEATURE.getOption(), new GuaranteedStructuresView());
    }

    @Override
    public void extendPanel(FeaturePanel<ChosenStructures> panel) {
        List<StructureSection> sections = panel.getStructures();
        Value<ChosenStructures> chosen = Value.of(ChosenStructures.NONE);
        Button button = Button.text(panel.getTheme().button(), CAPTION, () -> open(panel, sections, chosen));
        button.setLabel(() -> CommonComponents.optionNameValue(CAPTION, countOf(sections, chosen.get())));
        button.setTooltip(panel.getTheme().tooltip(), HINT);
        button.setVisible(() -> panel.isOffered() && panel.isKeepingOptions()
                && (!sections.isEmpty() || !chosen.get().keys().isEmpty()));
        panel.addComponent(button);
        panel.onShow(chosen::set);
        panel.takeValueFrom(chosen::get);
    }

    private static void open(FeaturePanel<ChosenStructures> panel, List<StructureSection> sections,
            Value<ChosenStructures> chosen) {
        Minecraft minecraft = Minecraft.getInstance();
        ScreenNavigation.open(minecraft, new GuaranteedStructuresScreen(ScreenNavigation.getOpenScreen(minecraft),
                panel.getDimensionTitle(), sections, chosen.get(), chosen::set));
    }

    private static Component countOf(List<StructureSection> sections, ChosenStructures chosen) {
        long count = sections.stream()
                .flatMap(section -> section.groups().stream())
                .flatMap(group -> group.offers().stream())
                .filter(offer -> chosen.contains(offer.structure()))
                .count();
        return count == 0 ? NONE_CHOSEN : Component.literal(Long.toString(count));
    }

    private GuaranteedStructuresView() {
    }
}
