package com.exoticworlds.compat.gate;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.Nullable;

public final class WithheldMixins {
    static final String RESOURCE_PREFIX = "exotic_worlds.withheld.";

    private static final char MEMBER_SEPARATOR = '#';

    public static boolean isWithheld(ClassLoader classLoader, String mixinClassName) {
        Method condition = findCondition(classLoader, mixinClassName);
        if (condition == null) {
            return false;
        }

        try {
            return (boolean) condition.invoke(null);
        } catch (ReflectiveOperationException failed) {
            throw new IllegalStateException(
                    RESOURCE_PREFIX + mixinClassName + " names " + condition + ", which cannot be called", failed);
        }
    }

    public static @Nullable Method findCondition(ClassLoader classLoader, String mixinClassName) {
        String resource = RESOURCE_PREFIX + mixinClassName;
        String reference = readReference(classLoader, resource);
        if (reference == null) {
            return null;
        }

        int separator = reference.indexOf(MEMBER_SEPARATOR);
        if (separator <= 0 || separator == reference.length() - 1) {
            throw new IllegalStateException(resource + " holds " + reference + ", not <class>#<method>");
        }

        try {
            Method condition = Class.forName(reference.substring(0, separator), false, classLoader)
                    .getMethod(reference.substring(separator + 1));
            if (condition.getReturnType() != boolean.class || !Modifier.isStatic(condition.getModifiers())) {
                throw new NoSuchMethodException(condition + " is not a static boolean method");
            }

            return condition;
        } catch (ReflectiveOperationException | LinkageError unresolved) {
            throw new IllegalStateException(
                    resource + " names " + reference + ", which is no public static boolean method on the class path",
                    unresolved);
        }
    }

    private static @Nullable String readReference(ClassLoader classLoader, String resource) {
        try (InputStream stream = classLoader.getResourceAsStream(resource)) {
            if (stream == null) {
                return null;
            }

            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException unreadable) {
            throw new IllegalStateException(resource + " cannot be read", unreadable);
        }
    }

    private WithheldMixins() {
    }
}
