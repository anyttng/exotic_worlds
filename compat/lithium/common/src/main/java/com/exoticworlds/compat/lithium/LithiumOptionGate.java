package com.exoticworlds.compat.lithium;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;

final class LithiumOptionGate {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String MIXIN_ROOT = "net.caffeinemc.mods.lithium.mixin.";
    private static final String MIXIN_CONFIG = "lithium.mixins.json";
    private static final String PLUGIN_KEY = "plugin";
    private static final String DISABLE_ALL_FIELD = "DISABLE_ALL_MIXINS";
    private static final String CONFIG_FIELD = "CONFIG";
    private static final String EFFECTIVE_OPTION_METHOD = "getEffectiveOptionForMixin";
    private static final String IS_ENABLED_METHOD = "isEnabled";

    private final String label;
    private final String mixinRule;
    private final ModPresence gate;

    LithiumOptionGate(String label, String mixinClass, ModPresence gate) {
        this.label = label;
        this.mixinRule = mixinClass.substring(MIXIN_ROOT.length());
        this.gate = gate;
    }

    boolean read(ClassLoader classLoader) {
        if (!this.gate.isAdmitted()) {
            return false;
        }

        try {
            boolean isEnabled = readOptionEnabled(classLoader);
            LOGGER.info("{} option_enabled={}", this.label, isEnabled);
            return isEnabled;
        } catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError unreadable) {
            // A read failure applies the mixin: an absent target then fails its apply in the log, while standing down leaves the seam blind and silent.
            LOGGER.warn("{} option_enabled=unreadable, applying", this.label, unreadable);
            return true;
        }
    }

    private boolean readOptionEnabled(ClassLoader classLoader) throws ReflectiveOperationException, IOException {
        return readOptionEnabled(Class.forName(readPluginClassName(classLoader), true, classLoader), this.mixinRule);
    }

    static String readPluginClassName(ClassLoader classLoader) throws IOException {
        try (InputStream config = classLoader.getResourceAsStream(MIXIN_CONFIG)) {
            if (config == null) {
                throw new IOException(MIXIN_CONFIG + " is not on the class path");
            }

            try (Reader reader = new InputStreamReader(config, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject().get(PLUGIN_KEY).getAsString();
            }
        }
    }

    static boolean readOptionEnabled(Class<?> plugin, String mixinRule) throws ReflectiveOperationException {
        if (readAllMixinsDisabled(plugin)) {
            return false;
        }

        Field configField = plugin.getDeclaredField(CONFIG_FIELD);
        configField.setAccessible(true);
        Object config = configField.get(null);
        if (config == null) {
            throw new IllegalStateException(plugin.getName() + "." + CONFIG_FIELD + " is not loaded yet");
        }

        Object option = config.getClass().getMethod(EFFECTIVE_OPTION_METHOD, String.class).invoke(config, mixinRule);
        return option != null && (Boolean) option.getClass().getMethod(IS_ENABLED_METHOD).invoke(option);
    }

    private static boolean readAllMixinsDisabled(Class<?> plugin) throws IllegalAccessException {
        try {
            return plugin.getField(DISABLE_ALL_FIELD).getBoolean(null);
        } catch (NoSuchFieldException absent) {
            return false;
        }
    }
}
