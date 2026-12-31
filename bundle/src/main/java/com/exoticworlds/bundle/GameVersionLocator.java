package com.exoticworlds.bundle;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import net.neoforged.neoforgespi.ILaunchContext;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFileCandidateLocator;
import net.neoforged.neoforgespi.locating.IncompatibleFileReporting;
import net.neoforged.neoforgespi.locating.ModFileDiscoveryAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GameVersionLocator implements IModFileCandidateLocator {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameVersionLocator.class);
    private static final String BUNDLE_ID = "exotic_worlds_bundle";
    private static final String INDEX = "/META-INF/" + BUNDLE_ID + ".properties";
    private static final String NEWEST_KEY = "newest";
    private static final String COMMON_KEY = "common";
    private static final String JAR_KEY_SUFFIX = ".jar";
    private static final String HASH_KEY_SUFFIX = ".sha256";
    private static final String CARRIED_KEY_SUFFIX = ".carried";
    private static final String CACHE_FOLDER = ".cache/" + BUNDLE_ID;

    @Override
    public void findCandidates(ILaunchContext context, IDiscoveryPipeline pipeline) {
        try {
            Path jar = extractFor(context.getVersions().mcVersion(), context.gameDirectory().resolve(CACHE_FOLDER));
            pipeline.addPath(jar, ModFileDiscoveryAttributes.DEFAULT, IncompatibleFileReporting.ERROR);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path extractFor(String gameVersion, Path cache) throws IOException {
        Properties index = new Properties();
        try (InputStream in = open(INDEX)) {
            index.load(in);
        }

        String version = index.containsKey(gameVersion + JAR_KEY_SUFFIX) ? gameVersion : index.getProperty(NEWEST_KEY);
        String nested = index.getProperty(version + JAR_KEY_SUFFIX);
        Path target = cache.resolve(index.getProperty(version + HASH_KEY_SUFFIX))
                .resolve(nested.substring(nested.lastIndexOf('/') + 1));
        if (!Files.isRegularFile(target)) {
            String carried = index.getProperty(version + CARRIED_KEY_SUFFIX);
            write(target, nested, index.getProperty(COMMON_KEY), carried == null ? List.of() : List.of(carried.split(",")));
        }

        dropOlderBuilds(cache, target.getParent());
        return target;
    }

    private static void dropOlderBuilds(Path cache, Path current) {
        try (Stream<Path> builds = Files.list(cache)) {
            for (Path build : builds.filter(build -> !build.equals(current)).toList()) {
                delete(build);
            }
        } catch (IOException | UncheckedIOException e) {
            LOGGER.warn("Could not delete the unused builds in {}", cache, e);
        }
    }

    private static void delete(Path build) throws IOException {
        try (Stream<Path> files = Files.walk(build)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(file);
            }
        }
    }

    private static void write(Path target, String build, String common, List<String> carried) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "join", ".tmp");
        try {
            try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temporary))) {
                join(out, List.of(open("/" + build), open("/" + common)));
                for (String mod : carried) {
                    writeCarried(out, mod);
                }
            }

            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void writeCarried(ZipOutputStream out, String mod) throws IOException {
        String[] paths = mod.split("\\|");
        Map<String, byte[]> parts = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(open("/" + paths[0]))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (entry.getName().equals(paths[1]) || entry.getName().equals(paths[2])) {
                    parts.put(entry.getName(), in.readAllBytes());
                }
            }
        }

        out.putNextEntry(new ZipEntry(paths[1]));
        ZipOutputStream nested = new ZipOutputStream(out);
        join(nested, List.of(new ByteArrayInputStream(parts.get(paths[1])), new ByteArrayInputStream(parts.get(paths[2]))));
        nested.finish();
        out.closeEntry();
    }

    private static void join(ZipOutputStream out, List<InputStream> parts) throws IOException {
        out.setLevel(Deflater.NO_COMPRESSION);
        Set<String> written = new HashSet<>();
        for (InputStream part : parts) {
            copyNew(part, out, written);
        }
    }

    private static void copyNew(InputStream part, ZipOutputStream out, Set<String> written) throws IOException {
        try (ZipInputStream in = new ZipInputStream(part)) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (written.add(entry.getName())) {
                    out.putNextEntry(new ZipEntry(entry.getName()));
                    in.transferTo(out);
                    out.closeEntry();
                }
            }
        }
    }

    private static InputStream open(String resource) throws IOException {
        InputStream in = GameVersionLocator.class.getResourceAsStream(resource);
        if (in == null) {
            throw new FileNotFoundException(BUNDLE_ID + " lacks " + resource);
        }

        return in;
    }

    @Override
    public String toString() {
        return BUNDLE_ID;
    }
}
