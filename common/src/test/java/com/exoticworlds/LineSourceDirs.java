package com.exoticworlds;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class LineSourceDirs {
    private static final String JAVA_DIRS_PROPERTY = "toroidal.javaDirs";
    private static final String RESOURCE_DIRS_PROPERTY = "toroidal.resourceDirs";
    private static final String MODULE_JAVA_DIRS_PROPERTY = "toroidal.%sJavaDirs";

    private LineSourceDirs() {
    }

    public static List<Path> getJavaDirs() {
        return readDirs(JAVA_DIRS_PROPERTY);
    }

    public static List<Path> getModuleJavaDirs(String module) {
        return readDirs(MODULE_JAVA_DIRS_PROPERTY.formatted(module));
    }

    public static List<Path> getResourceDirs() {
        return readDirs(RESOURCE_DIRS_PROPERTY);
    }

    public static Optional<Path> findResource(String name) {
        return getResourceDirs().stream().map(dir -> dir.resolve(name)).filter(Files::isRegularFile).findFirst();
    }

    private static List<Path> readDirs(String property) {
        String value = System.getProperty(property);
        assertNotNull(value, "the " + property + " system property names no directory");
        List<Path> dirs = Stream.of(value.split(Pattern.quote(File.pathSeparator)))
                .filter(dir -> !dir.isEmpty())
                .map(Path::of)
                .filter(Files::isDirectory)
                .toList();
        assertFalse(dirs.isEmpty(), "no directory the " + property + " system property names exists");
        return dirs;
    }
}
