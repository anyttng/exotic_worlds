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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

public final class LoaderlessPlatform implements Platform {
    private static final String NO_LOADER = "The vanilla test classpath has no loader";

    @Override
    public boolean isClient() {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public String modVersion() {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public String loaderName() {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public String loaderVersion() {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public void sendWorldShape(ServerPlayer player, ResourceKey<Level> dimension, Optional<ShapeModel> shape) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public void sendPositionRows(ServerPlayer player, PositionRowsPayload rows) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public boolean canSendChunkSeats(ServerPlayer player) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public boolean sendDimensionChoices(ServerPlayer player, DimensionChoicesPayload choices) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public void sendDimensionChoicesUpdate(DimensionChoicesUpdatePayload update) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public void postLevelUnload(MinecraftServer server, ServerLevel level) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public void postLevelLoad(MinecraftServer server, ServerLevel level) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public IntFunction<RegistryFriendlyByteBuf> packetBuffers(ServerPlayer player) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public LevelStem withGenerator(LevelStem stem, ChunkGenerator generator) {
        return new LevelStem(stem.type(), generator);
    }

    @Override
    public Path configDir() {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public Optional<String> modName(String modId) {
        throw new UnsupportedOperationException(NO_LOADER);
    }

    @Override
    public Optional<String> modIdOfResource(String path) {
        throw new UnsupportedOperationException(NO_LOADER);
    }
}
