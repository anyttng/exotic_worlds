package com.exoticworlds.compat.gate;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.common.base.Splitter;
import com.google.gson.JsonObject;

import com.exoticworlds.LineSourceDirs;

class BetterEndOriginalBuildGatesTest {
    private static final String BETTER_END_CONFIG = "exotic_worlds.compat.betterend.mixins.json";
    private static final String GET_GATES_METHOD = "getGates";
    private static final String IS_ADMITTED_METHOD = "isAdmitted";

    private static final class OriginalBuildLoader extends URLClassLoader {
        private static final String JARS_PROPERTY = "toroidal.betterEndOriginal";
        private static final List<String> OWNED_PACKAGES =
                List.of("org/betterx/betterend/", "org/betterx/bclib/", "com/exoticworlds/");

        static {
            registerAsParallelCapable();
        }

        private OriginalBuildLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        static OriginalBuildLoader ofOriginalBetterEnd() throws Exception {
            String jars = System.getProperty(JARS_PROPERTY);
            assertNotNull(jars, JARS_PROPERTY + " names no jar: the suite runs from common's test task");
            List<URL> urls = new ArrayList<>();
            for (String jar : Splitter.on(File.pathSeparatorChar).omitEmptyStrings().split(jars)) {
                urls.add(Path.of(jar).toUri().toURL());
            }

            urls.add(ModPresence.class.getProtectionDomain().getCodeSource().getLocation());
            return new OriginalBuildLoader(urls.toArray(URL[]::new),
                    BetterEndOriginalBuildGatesTest.class.getClassLoader());
        }

        private static boolean isOwned(String internalName) {
            return OWNED_PACKAGES.stream().anyMatch(internalName::startsWith);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!isOwned(name.replace('.', '/'))) {
                return super.loadClass(name, resolve);
            }

            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) {
                    loaded = findClass(name);
                }

                if (resolve) {
                    resolveClass(loaded);
                }

                return loaded;
            }
        }

        @Override
        public @Nullable URL getResource(String name) {
            return isOwned(name) ? findResource(name) : super.getResource(name);
        }
    }

    static Stream<String> originalBuildConfigs() {
        return Stream.concat(Stream.of(BETTER_END_CONFIG), CompatGatesTest.ORIGINAL_BETTER_END_CONFIGS.stream());
    }

    @ParameterizedTest
    @MethodSource("originalBuildConfigs")
    void everyBetterEndGateAdmitsTheOriginalBuild(String configName) throws Exception {
        Path config = LineSourceDirs.findResource(configName)
                .orElseThrow(() -> new AssertionError(configName + " is in no resource dir of the line"));
        JsonObject json = CompatGatesTest.read(config);
        try (OriginalBuildLoader loader = OriginalBuildLoader.ofOriginalBetterEnd()) {
            Object plugin = Class.forName(json.get(CompatGatesTest.PLUGIN_KEY).getAsString(), true, loader)
                    .getDeclaredConstructor().newInstance();
            for (Object gate : (List<?>) plugin.getClass().getMethod(GET_GATES_METHOD).invoke(plugin)) {
                assertTrue((Boolean) gate.getClass().getMethod(IS_ADMITTED_METHOD).invoke(gate),
                        configName + ": a gate refuses the original BetterEnd build; the refusal line in"
                                + " the test log names the mixin and the member");
            }
        }
    }
}
