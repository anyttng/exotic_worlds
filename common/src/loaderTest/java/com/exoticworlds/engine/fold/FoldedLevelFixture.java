package com.exoticworlds.engine.fold;

import java.lang.reflect.Field;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

final class FoldedLevelFixture {
    private static final String UNSAFE_CLASS = "sun.misc.Unsafe";
    private static final String UNSAFE_FIELD = "theUnsafe";
    private static final String ALLOCATE_INSTANCE = "allocateInstance";
    private static final String FOLD_FIELD = "exotic_worlds$fold";

    static ServerLevel unstartedLevel(WorldFold fold) throws ReflectiveOperationException {
        Class<?> unsafeClass = Class.forName(UNSAFE_CLASS);
        Field unsafeField = unsafeClass.getDeclaredField(UNSAFE_FIELD);
        unsafeField.setAccessible(true);
        ServerLevel level = (ServerLevel) unsafeClass.getMethod(ALLOCATE_INSTANCE, Class.class)
                .invoke(unsafeField.get(null), ServerLevel.class);
        Field foldField = Level.class.getDeclaredField(FOLD_FIELD);
        foldField.setAccessible(true);
        foldField.set(level, fold);
        return level;
    }

    private FoldedLevelFixture() {
    }
}
