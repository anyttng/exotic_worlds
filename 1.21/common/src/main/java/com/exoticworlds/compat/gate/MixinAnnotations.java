package com.exoticworlds.compat.gate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

final class MixinAnnotations {
    static final String VALUE_KEY = "value";

    private static final int NAME_VALUE_PAIR = 2;

    private MixinAnnotations() {
    }

    static List<AnnotationNode> of(ClassNode element) {
        return joined(element.visibleAnnotations, element.invisibleAnnotations);
    }

    static List<AnnotationNode> of(FieldNode element) {
        return joined(element.visibleAnnotations, element.invisibleAnnotations);
    }

    static List<AnnotationNode> of(MethodNode element) {
        return joined(element.visibleAnnotations, element.invisibleAnnotations);
    }

    static Optional<AnnotationNode> find(List<AnnotationNode> annotations, String descriptor) {
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc.equals(descriptor)) {
                return Optional.of(annotation);
            }
        }

        return Optional.empty();
    }

    static Optional<Object> getElement(AnnotationNode annotation, String name) {
        if (annotation.values == null) {
            return Optional.empty();
        }

        for (int index = 0; index + 1 < annotation.values.size(); index += NAME_VALUE_PAIR) {
            if (name.equals(annotation.values.get(index))) {
                return Optional.of(annotation.values.get(index + 1));
            }
        }

        return Optional.empty();
    }

    static List<?> getValues(AnnotationNode annotation, String name) {
        return getElement(annotation, name)
                .<List<?>>map(value -> value instanceof List<?> array ? array : List.of(value))
                .orElse(List.of());
    }

    static List<String> getStrings(AnnotationNode annotation, String name) {
        List<String> strings = new ArrayList<>();
        for (Object value : getValues(annotation, name)) {
            strings.add(asString(value));
        }

        return strings;
    }

    static List<AnnotationNode> getNested(AnnotationNode annotation, String name) {
        List<AnnotationNode> getNested = new ArrayList<>();
        for (Object value : getValues(annotation, name)) {
            if (value instanceof AnnotationNode inner) {
                getNested.add(inner);
            }
        }

        return getNested;
    }

    static String getString(AnnotationNode annotation, String name) {
        return getElement(annotation, name).map(MixinAnnotations::asString).orElse("");
    }

    static int getInteger(AnnotationNode annotation, String name, int fallback) {
        return getElement(annotation, name)
                .map(value -> value instanceof Integer number ? number : fallback)
                .orElse(fallback);
    }

    static String asString(Object value) {
        return value instanceof String string ? string : "";
    }

    private static List<AnnotationNode> joined(@Nullable List<AnnotationNode> visible,
            @Nullable List<AnnotationNode> invisible) {
        List<AnnotationNode> annotations = new ArrayList<>();
        if (visible != null) {
            annotations.addAll(visible);
        }
        if (invisible != null) {
            annotations.addAll(invisible);
        }
        return annotations;
    }
}
