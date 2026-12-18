package com.exoticworlds.platform;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.IntFunction;

import com.exoticworlds.core.world.ShapeModel;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.DimensionChoicesUpdatePayload;
import com.exoticworlds.engine.net.PositionRowsPayload;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

public interface Platform {
    boolean isClient();

    String modVersion();

    String loaderName();

    String loaderVersion();

    void sendWorldShape(ServerPlayer player, ResourceKey<Level> dimension, ShapeModel shape);

    void sendPositionRows(ServerPlayer player, PositionRowsPayload rows);

    // mc/26.1+: the 26.x lines send held chunk seats, 1.21 has none to send.
    boolean canSendChunkSeats(ServerPlayer player);

    boolean sendDimensionChoices(ServerPlayer player, DimensionChoicesPayload choices);

    void sendDimensionChoicesUpdate(DimensionChoicesUpdatePayload update);

    void postLevelUnload(MinecraftServer server, ServerLevel level);

    void postLevelLoad(MinecraftServer server, ServerLevel level);

    IntFunction<RegistryFriendlyByteBuf> packetBuffers(ServerPlayer player);

    LevelStem withGenerator(LevelStem stem, ChunkGenerator generator);

    Path configDir();

    Optional<String> modName(String modId);

    Optional<String> modIdOfResource(String path);
}
