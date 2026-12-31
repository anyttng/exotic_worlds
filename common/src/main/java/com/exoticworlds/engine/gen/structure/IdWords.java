package com.exoticworlds.engine.gen.structure;

import java.util.Arrays;
import java.util.stream.Collectors;

import com.exoticworlds.core.registry.ResourceKeys;

import net.minecraft.resources.ResourceKey;

final class IdWords {
    private static final String NAMESPACE_SEPARATOR = ":";
    private static final String WORD_SEPARATORS = "[_/.-]+";
    private static final String SPACE = " ";

    static String of(ResourceKey<?> key) {
        String id = ResourceKeys.toIdText(key);
        return of(id.substring(id.indexOf(NAMESPACE_SEPARATOR) + 1));
    }

    static String of(String idPart) {
        return Arrays.stream(idPart.split(WORD_SEPARATORS))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(SPACE));
    }

    private IdWords() {
    }
}
