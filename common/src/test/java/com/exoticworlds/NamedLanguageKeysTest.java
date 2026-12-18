package com.exoticworlds;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

import com.google.gson.JsonParser;

class NamedLanguageKeysTest {
    private static final String REFERENCE_RESOURCE = "/assets/exotic_worlds/lang/en_us.json";
    private static final String KEY_SEPARATOR = ".";
    private static final String NAMESPACE_SEGMENT = KEY_SEPARATOR + ExoticWorlds.MODID + KEY_SEPARATOR;
    private static final String CLASS_SUFFIX = ".class";
    private static final char INTERNAL_NAME_SEPARATOR = '/';
    private static final char CLASS_NAME_SEPARATOR = '.';
    private static final String NAMED_KEY_SEPARATOR = ": ";
    private static final String LINE_SEPARATOR = "\n";

    @Test
    void everyKeyTheCodeNamesIsInTheReference() throws IOException, URISyntaxException {
        Set<String> keys = readReferenceKeys();
        Set<String> prefixes = keyPrefixesOf(keys);
        assertFalse(prefixes.isEmpty(), REFERENCE_RESOURCE + ": no key carries " + NAMESPACE_SEGMENT);

        Path classes = Path.of(ExoticWorlds.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertTrue(Files.isDirectory(classes), classes + ": the mod's classes are not a directory");

        Set<String> missing = new TreeSet<>();
        for (Path file : listClassFiles(classes)) {
            ClassNode node = readClass(file);
            String className = node.name.replace(INTERNAL_NAME_SEPARATOR, CLASS_NAME_SEPARATOR);
            stringConstantsOf(node).stream()
                    .filter(constant -> isWholeKey(constant, prefixes) && !keys.contains(constant))
                    .forEach(constant -> missing.add(className + NAMED_KEY_SEPARATOR + constant));
        }
        assertTrue(missing.isEmpty(), REFERENCE_RESOURCE + " lacks keys the code names:" + LINE_SEPARATOR
                + String.join(LINE_SEPARATOR, missing));
    }

    private static Set<String> readReferenceKeys() throws IOException {
        try (InputStream stream = NamedLanguageKeysTest.class.getResourceAsStream(REFERENCE_RESOURCE)) {
            assertNotNull(stream, "missing jar resource " + REFERENCE_RESOURCE);
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new TreeSet<>(JsonParser.parseReader(reader).getAsJsonObject().keySet());
            }
        }
    }

    private static Set<String> keyPrefixesOf(Set<String> keys) {
        Set<String> prefixes = new TreeSet<>();
        for (String key : keys) {
            int namespace = key.indexOf(NAMESPACE_SEGMENT);
            if (namespace > 0) {
                prefixes.add(key.substring(0, namespace + NAMESPACE_SEGMENT.length()));
            }
        }
        return prefixes;
    }

    private static boolean isWholeKey(String constant, Set<String> prefixes) {
        return !constant.endsWith(KEY_SEPARATOR) && prefixes.stream().anyMatch(constant::startsWith);
    }

    private static List<Path> listClassFiles(Path classes) throws IOException {
        try (Stream<Path> files = Files.walk(classes)) {
            return files.filter(file -> file.getFileName().toString().endsWith(CLASS_SUFFIX)).sorted().toList();
        }
    }

    private static ClassNode readClass(Path file) throws IOException {
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(file)).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    private static Set<String> stringConstantsOf(ClassNode node) {
        Set<String> constants = new TreeSet<>();
        for (FieldNode field : node.fields) {
            if (field.value instanceof String constant) {
                constants.add(constant);
            }
        }
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof LdcInsnNode ldc && ldc.cst instanceof String constant) {
                    constants.add(constant);
                }
            }
        }
        return constants;
    }
}
