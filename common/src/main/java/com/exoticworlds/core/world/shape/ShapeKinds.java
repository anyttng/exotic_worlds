package com.exoticworlds.core.world.shape;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.registry.StartupRegistry;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;

public final class ShapeKinds {
    private static final StartupRegistry<Integer, ShapeKind<?>> BY_WIRE_ID =
            new StartupRegistry<>("Shape kinds by wire id");

    private static final StartupRegistry<String, ShapeKind<?>> BY_SAVED_KEY =
            new StartupRegistry<>("Shape kinds by saved key");

    public static void register(ShapeKind<?> kind) {
        BY_WIRE_ID.register(kind.wireId(), kind);
        BY_SAVED_KEY.register(kind.savedKey(), kind);
    }

    public static List<Class<? extends WorldFold>> getFoldTypes() {
        return BY_WIRE_ID.getEntries().values().stream()
                .<Class<? extends WorldFold>>flatMap(kind -> kind.foldTypes().stream())
                .toList();
    }

    static boolean isRegistered(ShapeKind<?> kind) {
        return BY_WIRE_ID.getEntries().get(kind.wireId()) == kind;
    }

    static @Nullable ShapeKind<?> ofWireId(int wireId) {
        return BY_WIRE_ID.getEntries().get(wireId);
    }

    static <T> @Nullable ShapeKind<?> ofSaved(DynamicOps<T> ops, T saved) {
        MapLike<T> fields = ops.getMap(saved).result().orElse(null);
        if (fields != null) {
            for (ShapeKind<?> kind : BY_SAVED_KEY.getEntries().values()) {
                if (!kind.savedKey().equals(ShapeKind.UNKEYED) && fields.get(kind.savedKey()) != null) {
                    return kind;
                }
            }
        }

        return BY_SAVED_KEY.getEntries().get(ShapeKind.UNKEYED);
    }

    private ShapeKinds() {
    }
}
