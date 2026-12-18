package com.exoticworlds.engine.net;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.registry.StartupRegistry;
import com.mojang.logging.LogUtils;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ComponentPositions {
    @FunctionalInterface
    public interface Mover {
        Object moved(Object stored, UnaryOperator<Object> seat);
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Mover WALK = (stored, seat) -> seat.apply(stored);

    private static final ResourceLocation LODESTONE_TRACKER_ID = ResourceLocation.withDefaultNamespace("lodestone_tracker");

    private static final StartupRegistry<ResourceLocation, Mover> REGISTERED = new StartupRegistry<>("Component positions");

    private static volatile Map<DataComponentType<?>, Mover> named = Map.of();

    // mc/1.21: registers the plain position components of Create and Aeronautics.
    public static void register(ResourceLocation componentId) {
        register(componentId, WALK);
    }

    // mc/1.21: registers Electro Energetics' node components with WireNodes.moved.
    public static void register(ResourceLocation componentId, Mover mover) {
        REGISTERED.register(componentId, mover);
    }

    public static void declare(Set<ResourceLocation> componentIds) {
        named = resolve(javaRows(), componentIds, BuiltInRegistries.DATA_COMPONENT_TYPE::get);
    }

    public static @Nullable Mover getMover(DataComponentType<?> type) {
        return named.get(type);
    }

    static ItemStack canonical(ItemStack stack, TranslationContext context) {
        FoldedValue.Leaves leaves = FoldedValue.toServer(context);
        return seatedIn(named, stack, stored -> FoldedValue.walk(context, leaves, stored));
    }

    static ItemStack seatedToward(ItemStack stack, TranslationContext context, Supplier<Vec3> anchor) {
        return seatedIn(named, stack, stored -> FoldedValue.toward(context, anchor, stored));
    }

    static DataComponentPredicate seatedToward(DataComponentPredicate predicate, TranslationContext context,
            Supplier<Vec3> anchor) {
        return seatedIn(named, predicate, stored -> FoldedValue.toward(context, anchor, stored));
    }

    static boolean hasRow(ItemStack stack) {
        return hasRow(named, stack);
    }

    static boolean isSeatMoved(ItemStack stack, WorldFold fold, ResourceKey<Level> dimension, Vec3 from, Vec3 to) {
        return isSeatMoved(named, stack, stored -> FoldedValue.toward(fold, dimension, from, stored),
                stored -> FoldedValue.toward(fold, dimension, to, stored));
    }

    static Map<ResourceLocation, Mover> javaRows() {
        Map<ResourceLocation, Mover> rows = new LinkedHashMap<>();
        rows.put(LODESTONE_TRACKER_ID, WALK);
        rows.putAll(REGISTERED.getEntries());
        return rows;
    }

    static Map<DataComponentType<?>, Mover> resolve(Map<ResourceLocation, Mover> javaRows, Set<ResourceLocation> declared,
            Function<ResourceLocation, @Nullable DataComponentType<?>> lookup) {
        Map<ResourceLocation, Mover> rows = new LinkedHashMap<>(javaRows);
        for (ResourceLocation id : declared) {
            if (rows.containsKey(id)) {
                LOGGER.warn("Component positions: a data file declares {}, which a registration already holds;"
                        + " the registration is kept", id);
            } else {
                rows.put(id, WALK);
            }
        }

        Map<DataComponentType<?>, Mover> resolved = new LinkedHashMap<>();
        rows.forEach((id, mover) -> {
            DataComponentType<?> type = lookup.apply(id);
            if (type == null) {
                LOGGER.warn("Component positions: no component type is registered as {}; its row is skipped", id);
            } else {
                resolved.put(type, mover);
            }
        });

        return Map.copyOf(resolved);
    }

    static ItemStack seatedIn(Map<DataComponentType<?>, Mover> rows, ItemStack stack, UnaryOperator<Object> seat) {
        ItemStack seated = stack;
        for (Map.Entry<DataComponentType<?>, Mover> row : rows.entrySet()) {
            Object stored = stack.getComponents().get(row.getKey());
            if (stored == null) {
                continue;
            }

            Object moved = row.getValue().moved(stored, seat);
            if (moved != stored) {
                if (seated == stack) {
                    seated = stack.copy();
                }

                set(seated, row.getKey(), moved);
            }
        }

        return seated;
    }

    static DataComponentPredicate seatedIn(Map<DataComponentType<?>, Mover> rows, DataComponentPredicate predicate,
            UnaryOperator<Object> seat) {
        PatchedDataComponentMap expected = PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, predicate.asPatch());
        boolean isMoved = false;
        for (Map.Entry<DataComponentType<?>, Mover> row : rows.entrySet()) {
            Object stored = expected.get(row.getKey());
            if (stored == null) {
                continue;
            }

            Object moved = row.getValue().moved(stored, seat);
            if (moved != stored) {
                set(expected, row.getKey(), moved);
                isMoved = true;
            }
        }

        return isMoved ? DataComponentPredicate.allOf(expected) : predicate;
    }

    static boolean hasRow(Map<DataComponentType<?>, Mover> rows, ItemStack stack) {
        for (DataComponentType<?> type : rows.keySet()) {
            if (stack.getComponents().has(type)) {
                return true;
            }
        }

        return false;
    }

    static boolean isSeatMoved(Map<DataComponentType<?>, Mover> rows, ItemStack stack, UnaryOperator<Object> from,
            UnaryOperator<Object> to) {
        for (Map.Entry<DataComponentType<?>, Mover> row : rows.entrySet()) {
            Object stored = stack.getComponents().get(row.getKey());
            if (stored != null && !row.getValue().moved(stored, from).equals(row.getValue().moved(stored, to))) {
                return true;
            }
        }

        return false;
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(ItemStack stack, DataComponentType<T> type, Object value) {
        stack.set(type, (T) value);
    }

    @SuppressWarnings("unchecked")
    private static <T> void set(PatchedDataComponentMap components, DataComponentType<T> type, Object value) {
        components.set(type, (T) value);
    }

    private ComponentPositions() {
    }
}
