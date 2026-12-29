package com.exoticworlds.bundle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import net.neoforged.fml.loading.VersionInfo;
import net.neoforged.neoforgespi.ILaunchContext;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;

class GameVersionLocatorTest {
    @TempDir
    Path gameDirectory;

    @ParameterizedTest
    @CsvSource({"26.2,older", "26.3,newer", "26.9,newer"})
    void joinsTheSharedFilesToTheBuildOfTheGameOrTheNewest(String gameVersion, String expected) throws IOException {
        assertEquals(Map.of("build.txt", expected, "fabric.mod.json", expected, "shared.txt", "shared"),
                read(locate(gameVersion)));
    }

    @Test
    void joinsTheCarriedModOfTheGameIntoTheJar() throws IOException {
        Path carried = this.gameDirectory.resolve("carried.jar");
        try (ZipFile zip = new ZipFile(locate("26.1").toFile())) {
            Files.write(carried, zip.getInputStream(zip.getEntry("META-INF/jars/carried-older.jar")).readAllBytes());
        }

        assertEquals(Map.of("build.txt", "older", "fabric.mod.json", "older", "shared.txt", "shared"), read(carried));
    }

    @Test
    void takesTheJoinedJarOnTheNextStart() throws IOException {
        Path first = locate("26.2");
        Files.writeString(first, "kept");

        assertEquals("kept", Files.readString(locate("26.2")));
    }

    @Test
    void deletesTheBuildsOfAnEarlierBundle() throws IOException {
        Path earlier = this.gameDirectory.resolve(".cache/exotic_worlds_bundle/earlier/build.jar");
        Files.createDirectories(earlier.getParent());
        Files.writeString(earlier, "unused");

        Path current = locate("26.2");

        assertTrue(Files.isRegularFile(current));
        assertFalse(Files.exists(earlier.getParent()));
    }

    private static Map<String, String> read(Path jar) throws IOException {
        Map<String, String> contents = new HashMap<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                contents.put(entry.getName(), new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8));
            }
        }

        return contents;
    }

    private Path locate(String gameVersion) {
        List<Path> located = new ArrayList<>();
        ILaunchContext context = stub(ILaunchContext.class, (method, arguments) -> switch (method) {
            case "getVersions" -> new VersionInfo("", gameVersion, "");
            case "gameDirectory" -> this.gameDirectory;
            default -> throw new UnsupportedOperationException(method);
        });
        IDiscoveryPipeline pipeline = stub(IDiscoveryPipeline.class, (method, arguments) -> {
            located.add((Path) arguments[0]);
            return Optional.empty();
        });

        new GameVersionLocator().findCandidates(context, pipeline);
        assertEquals(1, located.size());
        return located.getFirst();
    }

    private interface Answer {
        Object to(String method, Object[] arguments);
    }

    private static <T> T stub(Class<T> type, Answer answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, arguments) -> answer.to(method.getName(), arguments)));
    }
}
