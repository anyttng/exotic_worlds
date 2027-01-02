package com.exoticworlds.platform;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.IntFunction;

import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.engine.net.ChunkSeatPayload;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.DimensionChoicesUpdatePayload;
import com.exoticworlds.engine.net.PositionRowsPayload;
import com.exoticworlds.engine.net.WrappingSettingsPayload;

import io.netty.buffer.Unpooled;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeVersion;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforgespi.language.IModInfo;

public final class NeoForgePlatform implements Platform {
    private final ModContainer modContainer;

    public NeoForgePlatform(ModContainer modContainer) {
        this.modContainer = modContainer;
    }

    @Override
    public boolean isClient() {
        return FMLEnvironment.getDist() == Dist.CLIENT;
    }

    @Override
    public String modVersion() {
        return modContainer.getModInfo().getVersion().toString();
    }

    @Override
    public String loaderName() {
        return "neoforge";
    }

    @Override
    public String loaderVersion() {
        return NeoForgeVersion.getVersion();
    }

    @Override
    public void sendWorldShape(ServerPlayer player, ResourceKey<Level> dimension, Optional<ShapeModel> shape) {
        if (player.connection.hasChannel(WrappingSettingsPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new WrappingSettingsPayload(dimension, shape));
        }
    }

    @Override
    public void sendPositionRows(ServerPlayer player, PositionRowsPayload rows) {
        if (player.connection.hasChannel(PositionRowsPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, rows);
        }
    }

    @Override
    public boolean canSendChunkSeats(ServerPlayer player) {
        return player.connection.hasChannel(ChunkSeatPayload.TYPE);
    }

    @Override
    public boolean sendDimensionChoices(ServerPlayer player, DimensionChoicesPayload choices) {
        if (!player.connection.hasChannel(DimensionChoicesPayload.TYPE)) {
            return false;
        }

        PacketDistributor.sendToPlayer(player, choices);
        return true;
    }

    @Override
    public void sendDimensionChoicesUpdate(DimensionChoicesUpdatePayload update) {
        ClientPacketDistributor.sendToServer(update);
    }

    @Override
    public void postLevelUnload(MinecraftServer server, ServerLevel level) {
        NeoForge.EVENT_BUS.post(new LevelEvent.Unload(level));
    }

    @Override
    public void postLevelLoad(MinecraftServer server, ServerLevel level) {
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
    }

    @Override
    public IntFunction<RegistryFriendlyByteBuf> packetBuffers(ServerPlayer player) {
        return capacity -> new RegistryFriendlyByteBuf(
                Unpooled.buffer(capacity), player.registryAccess(), player.connection.getConnectionType());
    }

    @Override
    public LevelStem withGenerator(LevelStem stem, ChunkGenerator generator) {
        return new LevelStem(stem.type(), generator, stem.seedOverride());
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public Optional<String> modName(String modId) {
        return ModList.get().getModContainerById(modId).map(container -> container.getModInfo().getDisplayName());
    }

    @Override
    public Optional<String> modIdOfResource(String path) {
        return ModList.get().getModFiles().stream()
                .filter(file -> file.getFile().getContents().containsFile(path))
                .flatMap(file -> file.getMods().stream())
                .map(IModInfo::getModId)
                .findFirst();
    }
}
