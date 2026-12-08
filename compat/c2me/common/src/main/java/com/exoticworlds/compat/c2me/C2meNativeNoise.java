package com.exoticworlds.compat.c2me;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;

public final class C2meNativeNoise {
    private static final Logger LOGGER = LogUtils.getLogger();

    static final List<String> MIXINS = List.of("BlendedNoiseComputeMixin", "NormalNoiseValueMixin");

    private static final String ENTRY_POINT_CLASS = "com.ishland.c2me.opts.natives_math.ModuleEntryPoint";
    private static final String ENABLED_FIELD = "enabled";

    static final ModPresence GATE = ModPresence.gate(LOGGER, "[ew/c2me-compat] gate native_noise_present")
            .probing("com/ishland/c2me/opts/natives_math/ModuleEntryPoint.class")
            .checking(C2meMixinPlugin.CONFIG, MIXINS::contains)
            .modPackages(C2meMixinPlugin.C2ME_PACKAGE, C2meMixinPlugin.FLOWSCHED_PACKAGE)
            .scanning(C2meNativeNoise.class.getSimpleName()::equals)
            .build();

    public static boolean isOverwritingNoise() {
        return NativeAcceleration.IS_ENABLED;
    }

    static boolean readNativeAcceleration(ClassLoader classLoader) {
        try {
            Field enabled = Class.forName(ENTRY_POINT_CLASS, true, classLoader).getDeclaredField(ENABLED_FIELD);
            if (enabled.getType() != boolean.class || !Modifier.isStatic(enabled.getModifiers())) {
                throw new NoSuchFieldException(enabled + " is no longer a static boolean");
            }

            enabled.setAccessible(true);
            boolean isEnabled = enabled.getBoolean(null);
            LOGGER.info("[ew/c2me-compat] gate c2me_present=true native_noise={}", isEnabled);
            return isEnabled;
        } catch (ClassNotFoundException absent) {
            return false;
        } catch (UnsupportedClassVersionError newerJava) {
            LOGGER.info("[ew/c2me-compat] gate c2me_present=true native_noise=false java_too_old=true");
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError changed) {
            // A read failure assumes C2ME overwrites the noise: the wrap is right over either body, the overwrite is not.
            LOGGER.warn("[ew/c2me-compat] cannot read {}.{}, assuming C2ME overwrites BlendedNoise and NormalNoise",
                    ENTRY_POINT_CLASS, ENABLED_FIELD, changed);
            return true;
        }
    }

    private static final class NativeAcceleration {
        private static final boolean IS_ENABLED = readNativeAcceleration(C2meNativeNoise.class.getClassLoader());
    }

    private C2meNativeNoise() {
    }
}
