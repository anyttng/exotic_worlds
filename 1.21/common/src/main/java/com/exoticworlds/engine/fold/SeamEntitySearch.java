package com.exoticworlds.engine.fold;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFold.Folded;

import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.phys.AABB;

public final class SeamEntitySearch {
    public static AABB sectionReach(AABB box) {
        return box.inflate(CoordinateConstants.ENTITY_SECTION_SEARCH_GRACE, 0.0,
                CoordinateConstants.ENTITY_SECTION_SEARCH_GRACE);
    }

    public static boolean isCrossingSeam(WorldFold fold, AABB reach) {
        return fold.isWrapped() && fold.isCrossingBounds(reach);
    }

    public static final class Found<E extends EntityAccess> {
        private final Predicate<EntityAccess> firstOverlap;
        private final List<E> entities = new ArrayList<>();

        public Found(WorldFold fold, AABB box) {
            this.firstOverlap = firstOverlap(fold, box);
        }

        public void add(List<? extends E> walked) {
            for (E entity : walked) {
                if (this.firstOverlap.test(entity)) {
                    this.entities.add(entity);
                }
            }
        }

        public List<E> getEntities() {
            return this.entities;
        }
    }

    public static @Nullable List<Folded<AABB>> piecesAcrossSeam(WorldFold fold, AABB box) {
        AABB reach = sectionReach(box);
        return isCrossingSeam(fold, reach) ? fold.split(reach) : null;
    }

    public static <E extends EntityAccess> void forEach(WorldFold fold, AABB box, Consumer<E> output,
            BiConsumer<AABB, Consumer<E>> walk) {
        AABB reach = sectionReach(box);
        if (!isCrossingSeam(fold, reach)) {
            walk.accept(box, output);
            return;
        }

        Predicate<EntityAccess> firstOverlap = firstOverlap(fold, box);
        Consumer<E> once = entity -> {
            if (firstOverlap.test(entity)) {
                output.accept(entity);
            }
        };
        for (Folded<AABB> piece : fold.split(reach)) {
            walk.accept(piece.value(), once);
        }
    }

    public static <E extends EntityAccess> void forEachUntilAborted(WorldFold fold, AABB box,
            AbortableIterationConsumer<E> output, BiConsumer<AABB, AbortableIterationConsumer<E>> walk) {
        AABB reach = sectionReach(box);
        if (!isCrossingSeam(fold, reach)) {
            walk.accept(box, output);
            return;
        }

        Predicate<EntityAccess> firstOverlap = firstOverlap(fold, box);
        MutableBoolean aborted = new MutableBoolean();
        AbortableIterationConsumer<E> once = entity -> {
            if (!firstOverlap.test(entity)) {
                return AbortableIterationConsumer.Continuation.CONTINUE;
            }

            AbortableIterationConsumer.Continuation next = output.accept(entity);
            if (next.shouldAbort()) {
                aborted.setTrue();
            }

            return next;
        };
        for (Folded<AABB> piece : fold.split(reach)) {
            walk.accept(piece.value(), once);
            if (aborted.isTrue()) {
                return;
            }
        }
    }

    private static Predicate<EntityAccess> firstOverlap(WorldFold fold, AABB box) {
        List<Folded<AABB>> pieces = fold.split(box);
        Set<EntityAccess> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        return entity -> fold.isOverlapping(pieces, entity.getBoundingBox()) && seen.add(entity);
    }

    private SeamEntitySearch() {
    }
}
