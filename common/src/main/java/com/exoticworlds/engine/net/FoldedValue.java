package com.exoticworlds.engine.net;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.Contract;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.fold.FoldedCopies;
import com.exoticworlds.engine.seam.ClientPosition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FoldedValue {
    record Leaves(UnaryOperator<BlockPos> blockPos, UnaryOperator<Vec3> position, UnaryOperator<ChunkPos> chunkPos,
            Function<Vec3, DeckTransformation> deck) {
    }

    public static Object toward(TranslationContext context, Supplier<Vec3> anchor, Object value) {
        return toward(context, anchor, value, UnaryOperator.identity());
    }

    public static Object toward(TranslationContext context, Supplier<Vec3> anchor, Object value,
            UnaryOperator<Object> fallback) {
        return walk(context, towardLeaves(context, anchor), value, fallback);
    }

    public static Object toward(WorldFold fold, ResourceKey<Level> dimension, Vec3 anchor, Object value) {
        return walk(dimension, towardLeaves(fold, () -> anchor), value, UnaryOperator.identity());
    }

    static Leaves towardLeaves(TranslationContext context, Supplier<Vec3> anchor) {
        WorldFold fold = context.fold();
        ClientPosition mirror = context.clientPosition();
        return new Leaves(
                pos -> mirror.nearestCopy(fold, BlockPos.containing(anchor.get()), pos),
                position -> mirror.nearestCopy(fold, anchor.get(), position),
                chunkPos -> mirror.nearestCopy(fold, ChunkPositions.containing(BlockPos.containing(anchor.get())), chunkPos),
                center -> mirror.nearestCopyTransformation(fold, anchor.get(), center));
    }

    private static Leaves towardLeaves(WorldFold fold, Supplier<Vec3> anchor) {
        return new Leaves(
                pos -> fold.nearestCopy(BlockPos.containing(anchor.get()), pos),
                position -> fold.nearestCopy(anchor.get(), position),
                chunkPos -> fold.nearestCopy(ChunkPositions.containing(BlockPos.containing(anchor.get())), chunkPos),
                center -> fold.nearestCopyTransformation(anchor.get(), center));
    }

    static Leaves toClient(TranslationContext context) {
        return new Leaves(context::toClient, context::toClient, context::toClient, context::nearestCopyTransformation);
    }

    static Leaves toServer(TranslationContext context) {
        return new Leaves(context::toServer, context::toServer, context::toServer, context::toServerMove);
    }

    static Object walk(TranslationContext context, Leaves leaves, Object value) {
        return walk(context, leaves, value, UnaryOperator.identity());
    }

    static Object walk(TranslationContext context, Leaves leaves, Object value, UnaryOperator<Object> fallback) {
        return walk(context.dimension(), leaves, value, fallback);
    }

    static Object moved(ResourceKey<Level> dimension, DeckTransformation move, Object value) {
        return walk(dimension, new Leaves(move::apply, move::apply, move::apply, center -> move), value,
                UnaryOperator.identity());
    }

    static @Nullable Vec3 anchorOf(ResourceKey<Level> dimension, Object value) {
        FirstPosition first = new FirstPosition();
        walk(dimension, first.leaves(), value, UnaryOperator.identity());
        return first.position;
    }

    static BlockPos nearestCopy(TranslationContext context, Vec3 anchor, BlockPos pos) {
        return context.clientPosition().nearestCopy(context.fold(), BlockPos.containing(anchor), pos);
    }

    @Contract("_, _, !null, _ -> !null")
    private static @Nullable Object walk(ResourceKey<Level> dimension, Leaves leaves, @Nullable Object value,
            UnaryOperator<Object> fallback) {
        return switch (value) {
            case null -> null;
            case BlockPos pos -> leaves.blockPos().apply(pos);
            case Vec3 position -> leaves.position().apply(position);
            case ChunkPos chunkPos -> leaves.chunkPos().apply(chunkPos);
            case SectionPos sectionPos -> inside(leaves, sectionPos);
            case GlobalPos globalPos -> inside(dimension, leaves, globalPos);
            case AABB box -> leaves.deck().apply(box.getCenter()).apply(box);
            case Vector3dc vector -> inside(leaves, vector);
            case Optional<?> held -> inside(dimension, leaves, held, fallback);
            case List<?> values -> inside(dimension, leaves, values, fallback);
            default -> other(dimension, leaves, value, fallback);
        };
    }

    private static Object other(ResourceKey<Level> dimension, Leaves leaves, Object value,
            UnaryOperator<Object> fallback) {
        Object fallenBack = fallback.apply(value);
        if (fallenBack != value || !(value instanceof Record record)) {
            return fallenBack;
        }

        return RecordPayloadFold.getForm(record.getClass())
                .rebuilt(record, component -> walk(dimension, leaves, component, fallback));
    }

    private static Vector3dc inside(Leaves leaves, Vector3dc vector) {
        Vec3 position = new Vec3(vector.x(), vector.y(), vector.z());
        Vec3 foldedPosition = leaves.position().apply(position);
        return foldedPosition == position ? vector : new Vector3d(foldedPosition.x, foldedPosition.y, foldedPosition.z);
    }

    private static SectionPos inside(Leaves leaves, SectionPos sectionPos) {
        ChunkPos chunkPos = sectionPos.chunk();
        ChunkPos foldedChunkPos = leaves.chunkPos().apply(chunkPos);
        return foldedChunkPos == chunkPos ? sectionPos : SectionPos.of(foldedChunkPos, sectionPos.y());
    }

    private static GlobalPos inside(ResourceKey<Level> dimension, Leaves leaves, GlobalPos globalPos) {
        if (!globalPos.dimension().equals(dimension)) {
            return globalPos;
        }

        BlockPos foldedPos = leaves.blockPos().apply(globalPos.pos());
        return foldedPos == globalPos.pos() ? globalPos : GlobalPos.of(globalPos.dimension(), foldedPos);
    }

    private static Optional<?> inside(ResourceKey<Level> dimension, Leaves leaves, Optional<?> held,
            UnaryOperator<Object> fallback) {
        Object value = held.orElse(null);
        if (value == null) {
            return held;
        }

        Object foldedValue = walk(dimension, leaves, value, fallback);
        return foldedValue == value ? held : Optional.of(foldedValue);
    }

    @SuppressWarnings("unchecked")
    private static List<?> inside(ResourceKey<Level> dimension, Leaves leaves, List<?> values,
            UnaryOperator<Object> fallback) {
        return FoldedCopies.of((List<Object>) values, value -> walk(dimension, leaves, value, fallback));
    }

    private static final class FirstPosition {
        private @Nullable Vec3 position;

        Leaves leaves() {
            return new Leaves(
                    pos -> {
                        seen(Vec3.atCenterOf(pos));
                        return pos;
                    },
                    position -> {
                        seen(position);
                        return position;
                    },
                    chunkPos -> {
                        seen(Vec3.atCenterOf(chunkPos.getMiddleBlockPosition(0)));
                        return chunkPos;
                    },
                    center -> {
                        seen(center);
                        return DeckTransformation.IDENTITY;
                    });
        }

        private void seen(Vec3 candidate) {
            if (position == null) {
                position = candidate;
            }
        }
    }

    private FoldedValue() {
    }
}
