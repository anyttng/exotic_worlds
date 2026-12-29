package com.exoticworlds.platform;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.IntFunction;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.world.ShapeModel;
import com.exoticworlds.engine.net.ChunkSeatPayload;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.DimensionChoicesUpdatePayload;
import com.exoticworlds.engine.net.PositionRowsPayload;
import com.exoticworlds.engine.net.WrappingSettingsPayload;

import io.netty.buffer.Unpooled;


import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

public final class FabricPlatform implements Platform {
    private static final String LOADER_MOD_ID = "fabricloader";

    @Override
    public boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public String modVersion() {
        return versionOf(ExoticWorlds.MODID);
    }

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public String loaderVersion() {
        return versionOf(LOADER_MOD_ID);
    }

    private static String versionOf(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
    }

    @Override
    public void sendWorldShape(ServerPlayer player, ResourceKey<Level> dimension, Optional<ShapeModel> shape) {
        if (ServerPlayNetworking.canSend(player, WrappingSettingsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new WrappingSettingsPayload(dimension, shape));
        }
    }

    @Override
    public void sendPositionRows(ServerPlayer player, PositionRowsPayload rows) {
        if (ServerPlayNetworking.canSend(player, PositionRowsPayload.TYPE)) {
            ServerPlayNetworking.send(player, rows);
        }
    }

    @Override
    public boolean canSendChunkSeats(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, ChunkSeatPayload.TYPE);
    }

    @Override
    public boolean sendDimensionChoices(ServerPlayer player, DimensionChoicesPayload choices) {
        if (!ServerPlayNetworking.canSend(player, DimensionChoicesPayload.TYPE)) {
            return false;
        }

        ServerPlayNetworking.send(player, choices);
        return true;
    }

    @Override
    public void sendDimensionChoicesUpdate(DimensionChoicesUpdatePayload update) {
        ClientPlayNetworking.send(update);
    }

    @Override
    public void postLevelUnload(MinecraftServer server, ServerLevel level) {
        ServerWorldEvents.UNLOAD.invoker().onWorldUnload(server, level);
    }

    @Override
    public void postLevelLoad(MinecraftServer server, ServerLevel level) {
        ServerWorldEvents.LOAD.invoker().onWorldLoad(server, level);
    }

    @Override
    public IntFunction<RegistryFriendlyByteBuf> packetBuffers(ServerPlayer player) {
        return capacity -> new RegistryFriendlyByteBuf(Unpooled.buffer(capacity), player.registryAccess());
    }

    @Override
    public LevelStem withGenerator(LevelStem stem, ChunkGenerator generator) {
        return new LevelStem(stem.type(), generator);
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public Optional<String> modName(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(container -> container.getMetadata().getName());
    }

    @Override
    public Optional<String> modIdOfResource(String path) {
        return FabricLoader.getInstance().getAllMods().stream()
                .filter(mod -> mod.findPath(path).isPresent())
                .map(mod -> mod.getMetadata().getId())
                .findFirst();
    }
}
