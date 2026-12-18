package com.exoticworlds.engine.net;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class EnglishFallbacks {
    private static final String LANG_PATH = "/assets/" + ExoticWorlds.MODID + "/lang/" + Language.DEFAULT + ".json";
    private static final Map<String, String> TEXTS = loadTexts();

    public static Component withFallbacks(Component component) {
        MutableComponent filled = filledComponent(component);
        return filled == null ? component : filled;
    }

    private static @Nullable MutableComponent filledComponent(Component component) {
        ComponentContents contents = component.getContents();
        TranslatableContents filledContents = contents instanceof TranslatableContents translatable
                ? filledContents(translatable)
                : null;
        Style style = component.getStyle();
        Style filledStyle = filledStyle(style);
        List<Component> siblings = component.getSiblings();
        List<Component> filledSiblings = filledSiblings(siblings);
        if (filledContents == null && filledStyle == null && filledSiblings == null) {
            return null;
        }

        MutableComponent copy = MutableComponent.create(filledContents != null ? filledContents : contents)
                .setStyle(filledStyle != null ? filledStyle : style);
        (filledSiblings != null ? filledSiblings : siblings).forEach(copy::append);
        return copy;
    }

    private static @Nullable TranslatableContents filledContents(TranslatableContents contents) {
        Object[] args = contents.getArgs();
        Object[] filledArgs = null;
        for (int i = 0; i < args.length; i++) {
            MutableComponent filledArg = args[i] instanceof Component arg ? filledComponent(arg) : null;
            if (filledArg == null) {
                continue;
            }

            if (filledArgs == null) {
                filledArgs = args.clone();
            }

            filledArgs[i] = filledArg;
        }

        String fallback = contents.getFallback();
        String text = fallback == null ? TEXTS.get(contents.getKey()) : null;
        if (text == null && filledArgs == null) {
            return null;
        }

        return new TranslatableContents(contents.getKey(), text != null ? text : fallback,
                filledArgs != null ? filledArgs : args);
    }

    private static @Nullable Style filledStyle(Style style) {
        HoverEvent hover = style.getHoverEvent();
        Component text = hover == null ? null : HoverTexts.textOf(hover);
        MutableComponent filledText = text == null ? null : filledComponent(text);
        return filledText == null ? null : style.withHoverEvent(HoverTexts.showing(filledText));
    }

    private static @Nullable List<Component> filledSiblings(List<Component> siblings) {
        List<Component> filled = null;
        for (int i = 0; i < siblings.size(); i++) {
            MutableComponent filledSibling = filledComponent(siblings.get(i));
            if (filledSibling == null) {
                continue;
            }

            if (filled == null) {
                filled = new ArrayList<>(siblings);
            }

            filled.set(i, filledSibling);
        }

        return filled;
    }

    private static Map<String, String> loadTexts() {
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = EnglishFallbacks.class.getResourceAsStream(LANG_PATH)) {
            if (stream == null) {
                ExoticWorlds.LOGGER.error("[ew/lang] fallbacks_missing path={}", LANG_PATH);
                return Map.of();
            }

            Language.loadFromJson(stream, texts::put);
        } catch (IOException | RuntimeException failed) {
            ExoticWorlds.LOGGER.error("[ew/lang] fallbacks_unreadable path={}", LANG_PATH, failed);
            return Map.of();
        }

        return Map.copyOf(texts);
    }

    private EnglishFallbacks() {
    }
}
