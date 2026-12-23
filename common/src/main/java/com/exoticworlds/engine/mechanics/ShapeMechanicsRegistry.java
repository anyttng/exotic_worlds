package com.exoticworlds.engine.mechanics;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.registry.StartupRegistry;

public final class ShapeMechanicsRegistry {
    private static final StartupRegistry<Class<? extends WorldFold>, Function<WorldFold, ShapeMechanics>> FACTORIES =
            new StartupRegistry<>("Shape mechanics");

    public static <F extends WorldFold> void register(Class<F> foldType, Function<F, ShapeMechanics> factory) {
        FACTORIES.register(foldType, fold -> factory.apply(foldType.cast(fold)));
    }

    public static void requireRegistered(Collection<Class<? extends WorldFold>> foldTypes) {
        List<String> missing = foldTypes.stream()
                .filter(foldType -> !FACTORIES.getEntries().containsKey(foldType))
                .map(Class::getSimpleName)
                .toList();
        if (!missing.isEmpty()) {
            throw unregistered(missing);
        }
    }

    static ShapeMechanics create(WorldFold fold) {
        Function<WorldFold, ShapeMechanics> factory = FACTORIES.getEntries().get(fold.getClass());
        if (factory == null) {
            throw unregistered(List.of(fold.getClass().getSimpleName()));
        }

        return factory.apply(fold);
    }

    private static IllegalStateException unregistered(List<String> foldTypes) {
        return new IllegalStateException("No shape mechanics registered for " + foldTypes);
    }

    private ShapeMechanicsRegistry() {
    }
}
