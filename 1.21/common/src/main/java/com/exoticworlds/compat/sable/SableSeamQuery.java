package com.exoticworlds.compat.sable;

import java.util.List;
import java.util.function.Function;

import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;

import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.util.iterator.ListBackedFilterIterator;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SableSeamQuery {
    private static final double HALF = 0.5;

    public static Vec3 centerOf(BoundingBox3dc query) {
        return JomlVectors.center(query.minX(), query.minY(), query.minZ(), query.maxX(), query.maxY(), query.maxZ());
    }

    public static <T> Iterable<T> intersecting(WorldFold fold, List<T> candidates,
            Function<? super T, ? extends BoundingBox3dc> boxOf, BoundingBox3dc query) {
        return () -> {
            Vec3 queryCenter = centerOf(query);
            return new ListBackedFilterIterator<>(
                    candidate -> isIntersecting(fold, queryCenter, boxOf.apply(candidate), query), candidates);
        };
    }

    public static boolean isIntersecting(WorldFold fold, Vec3 queryCenter, BoundingBox3dc subLevelBox, BoundingBox3dc query) {
        if (subLevelBox.maxY() < query.minY() || subLevelBox.minY() > query.maxY()) {
            return false;
        }

        if (subLevelBox.intersects(query)) {
            return true;
        }

        double reachX = (subLevelBox.maxX() - subLevelBox.minX() + query.maxX() - query.minX()) * HALF;
        double reachZ = (subLevelBox.maxZ() - subLevelBox.minZ() + query.maxZ() - query.minZ()) * HALF;
        double centerX = (subLevelBox.minX() + subLevelBox.maxX()) * HALF;
        double centerZ = (subLevelBox.minZ() + subLevelBox.maxZ()) * HALF;
        if (fold.sqrDistanceBlocks(queryCenter.x, 0.0, queryCenter.z, centerX, 0.0, centerZ) > reachX * reachX + reachZ * reachZ) {
            return false;
        }

        AABB subLevelAabb = asAabb(subLevelBox);
        AABB nearest = fold.nearestCopyOriented(queryCenter, subLevelAabb).value();
        return nearest != subLevelAabb && query.intersects(nearest);
    }

    public static BoundingBox3dc nearestCopy(WorldFold fold, BoundingBox3dc anchor, BoundingBox3dc box) {
        AABB raw = asAabb(box);
        AABB nearest = fold.nearestCopyOriented(centerOf(anchor), raw).value();
        return nearest == raw ? box : new BoundingBox3d(nearest);
    }

    private static AABB asAabb(BoundingBox3dc box) {
        return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    private SableSeamQuery() {
    }
}
