package com.exoticworlds.engine.net;

import java.util.function.IntFunction;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class PacketTranslatorFixture {
    static final WorldFold FOLD =
            WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-32, 32, -32, 32)));
    static final WorldFold MIRRORED_FOLD = new DeckGroupFold(ShapeFixtures.mirrored(
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE),
            Direction.Axis.Z, 0), ShapeOptions.DEFAULT);
    static final RegistryAccess.Frozen REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    static final double MIRROR_X = 580.0;
    static final double MIRROR_Z = -700.0;

    static final BlockPos SERVER_BLOCK = new BlockPos(-510, 64, -505);
    static final BlockPos CLIENT_BLOCK = new BlockPos(514, 64, -505);
    static final BlockPos MIRRORED_SERVER_BLOCK = new BlockPos(-510, 64, 504);
    static final BlockPos SERVER_CARRIED_BLOCK = new BlockPos(-510, 64, -100);
    static final BlockPos CLIENT_CARRIED_BLOCK = new BlockPos(514, 64, -100);
    static final BlockPos MIRROR_CARRIED_BLOCK = new BlockPos(514, 64, -1124);
    static final ChunkPos SERVER_CHUNK = new ChunkPos(-32, -32);
    static final ChunkPos CLIENT_CHUNK = new ChunkPos(32, -32);

    static final double SERVER_X = -500.5;
    static final double CLIENT_X = 523.5;
    static final double SERVER_Z = 500.0;
    static final double CLIENT_Z = -524.0;

    static final Vec3 SERVER_CARRIED_POSITION = new Vec3(-510.5, 64.0, -100.5);
    static final Vec3 CLIENT_CARRIED_POSITION = new Vec3(513.5, 64.0, -100.5);
    static final Vec3 MIRROR_CARRIED_POSITION = new Vec3(513.5, 64.0, -1124.5);

    static final StreamCodec<RegistryFriendlyByteBuf, Vec3> POSITION_CODEC = StreamCodec.of(
            (buffer, position) -> {
                buffer.writeDouble(position.x);
                buffer.writeDouble(position.y);
                buffer.writeDouble(position.z);
            },
            buffer -> new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));

    static final EntityDataSerializer<Vec3> FOLDED_POSITION_SERIALIZER =
            EntityDataSerializer.forValueType(POSITION_CODEC);
    static final EntityDataSerializer<Vec3> UNFOLDED_POSITION_SERIALIZER =
            EntityDataSerializer.forValueType(POSITION_CODEC);

    static {
        PacketTranslator.registerEntityDataRewriter(FOLDED_POSITION_SERIALIZER,
                (position, context, anchor) -> context.fold().nearestCopy(anchor, position));
    }

    static final double PREVIOUS_LAP_X = -1468.0;
    static final double PREVIOUS_LAP_TARGET_X = -1524.5;

    static final int VIEW_DISTANCE_CHUNKS = 16;

    static final IntFunction<RegistryFriendlyByteBuf> BUFFERS =
            capacity -> new RegistryFriendlyByteBuf(Unpooled.buffer(capacity), REGISTRIES);

    static TranslationContext context() {
        return context(entityId -> null);
    }

    static TranslationContext mirroredContext() {
        ClientPosition mirror = new ClientPosition();
        mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, null, MIRRORED_FOLD);
        return new TranslationContext(MIRRORED_FOLD, mirror, BUFFERS, Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);
    }

    static TranslationContext contextAt(double x, double z) {
        ClientPosition receiver = new ClientPosition();
        receiver.rebase(x, z, Level.OVERWORLD, null, FOLD);
        return new TranslationContext(FOLD, receiver, BUFFERS, Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, false);
    }

    static TranslationContext context(IntFunction<Vec3> entityPosition) {
        return context(entityPosition, entityId -> null);
    }

    static TranslationContext context(IntFunction<Vec3> entityPosition, IntFunction<TagPositions.Subject> entity) {
        ClientPosition mirror = new ClientPosition();
        mirror.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, null, FOLD);
        return new TranslationContext(FOLD, mirror, BUFFERS, Level.OVERWORLD,
                VIEW_DISTANCE_CHUNKS, VIEW_DISTANCE_CHUNKS, entityPosition, entity, () -> {}, false);
    }

    private PacketTranslatorFixture() {
    }
}
