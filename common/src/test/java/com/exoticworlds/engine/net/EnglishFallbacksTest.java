package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

class EnglishFallbacksTest {
    private static final String LANG_PATH = "/assets/exotic_worlds/lang/en_us.json";
    private static final String TITLE_KEY = "advancements.exotic_worlds.circumnavigate.title";
    private static final String UNDECIDED_KEY = "commands.exotic_worlds.dimensions.undecided";
    private static final String HINT_KEY = "commands.exotic_worlds.dimensions.configure.hint";
    private static final String VANILLA_KEY = "command.failed";
    private static final String SET_FALLBACK = "Set by the sender";
    private static final String PREFIX = "[Exotic Worlds] ";
    private static final String LABEL = "Choose shape";

    private static final Map<String, String> ENGLISH = english();

    @Test
    void aKeyOfOursCarriesItsEnglishText() {
        Component sent = EnglishFallbacks.withFallbacks(Component.translatable(TITLE_KEY));

        assertEquals(ENGLISH.get(TITLE_KEY), translatable(sent).getFallback());
    }

    @Test
    void aVanillaKeyIsLeftAlone() {
        Component component = Component.translatable(VANILLA_KEY);

        assertSame(component, EnglishFallbacks.withFallbacks(component));
    }

    @Test
    void aFallbackTheSenderSetIsKept() {
        Component component = Component.translatableWithFallback(TITLE_KEY, SET_FALLBACK);

        assertSame(component, EnglishFallbacks.withFallbacks(component));
    }

    @Test
    void anArgumentOfOursIsFilledToo() {
        Component sent = EnglishFallbacks.withFallbacks(
                Component.translatable(UNDECIDED_KEY, Component.translatable(TITLE_KEY)));

        TranslatableContents contents = translatable(sent);
        assertEquals(ENGLISH.get(UNDECIDED_KEY), contents.getFallback());
        assertEquals(ENGLISH.get(TITLE_KEY), translatable((Component) contents.getArgs()[0]).getFallback());
    }

    @Test
    void aSiblingOfOursIsFilled() {
        Component sent = EnglishFallbacks.withFallbacks(
                Component.literal(PREFIX).append(Component.translatable(TITLE_KEY)));

        assertEquals(ENGLISH.get(TITLE_KEY), translatable(sent.getSiblings().get(0)).getFallback());
    }

    @Test
    void aHoverTextOfOursIsFilled() {
        Component sent = EnglishFallbacks.withFallbacks(Component.literal(LABEL)
                .withStyle(style -> style.withHoverEvent(HoverTexts.showing(Component.translatable(HINT_KEY)))));

        Component hoverText = HoverTexts.textOf(sent.getStyle().getHoverEvent());
        assertNotNull(hoverText);
        assertEquals(ENGLISH.get(HINT_KEY), translatable(hoverText).getFallback());
    }

    @Test
    void aTreeWithNothingOfOursIsReturnedAsIs() {
        Component component = Component.literal(PREFIX).append(Component.translatable(VANILLA_KEY));

        assertSame(component, EnglishFallbacks.withFallbacks(component));
    }

    private static TranslatableContents translatable(Component component) {
        return (TranslatableContents) component.getContents();
    }

    private static Map<String, String> english() {
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = EnglishFallbacksTest.class.getResourceAsStream(LANG_PATH)) {
            Language.loadFromJson(stream, texts::put);
        } catch (IOException failed) {
            throw new IllegalStateException(failed);
        }

        return texts;
    }
}
