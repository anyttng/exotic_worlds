package com.exoticworlds;

import com.exoticworlds.compat.create.CreateTranslation;
import com.exoticworlds.compat.railways.RailwaysTranslation;
import com.exoticworlds.compat.mapatlases.OpenAtlasScreenTranslation;
import com.exoticworlds.compat.moonlight.MoonlightParticles;
import com.exoticworlds.compat.northbound.NorthboundLatitude;
import com.exoticworlds.compat.polymer.PolymerPacketCarriers;
import com.exoticworlds.compat.supplementaries.SupplementariesPackets;
import com.exoticworlds.compat.ultimatemapatlases.AtlasLecternTranslation;
import com.exoticworlds.engine.gen.DimensionChoicesCommand;
import com.exoticworlds.engine.gen.LegacyGenerators;
import com.exoticworlds.engine.gen.structure.StructureFilesReloadListener;
import com.exoticworlds.engine.net.ChunkSeatPayload;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.DimensionChoicesUpdatePayload;
import com.exoticworlds.engine.net.OpenMenuTranslation;
import com.exoticworlds.engine.net.PositionRowsPayload;
import com.exoticworlds.engine.net.PositionRowsReloadListener;
import com.exoticworlds.engine.net.PositionRowsSync;
import com.exoticworlds.engine.net.WrappingSettingsPayload;
import com.exoticworlds.engine.seam.circumnavigation.WorldLoopCriteria;
import com.exoticworlds.platform.FabricPlatform;
import com.exoticworlds.platform.Platforms;
import com.exoticworlds.shape.StartupSetup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public class ExoticWorldsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ExoticWorlds.LOGGER.info("Exotic Worlds initializing");
        Platforms.set(new FabricPlatform());
        StartupSetup.registerAll();
        NorthboundLatitude.register();
        MoonlightParticles.register();
        SupplementariesPackets.register();

        Registry.register(BuiltInRegistries.CHUNK_GENERATOR,
                Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, LegacyGenerators.TOROIDAL_ID),
                LegacyGenerators.TOROIDAL_CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR,
                Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, LegacyGenerators.TOROIDAL_FLAT_ID),
                LegacyGenerators.TOROIDAL_FLAT_CODEC);
        Registry.register(BuiltInRegistries.TRIGGER_TYPES,
                Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, WorldLoopCriteria.CIRCUMNAVIGATE_ID),
                WorldLoopCriteria.CIRCUMNAVIGATE);

        PayloadTypeRegistry.clientboundPlay().register(WrappingSettingsPayload.TYPE, WrappingSettingsPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PositionRowsPayload.TYPE, PositionRowsPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ChunkSeatPayload.TYPE, ChunkSeatPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DimensionChoicesPayload.TYPE, DimensionChoicesPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DimensionChoicesUpdatePayload.TYPE,
                DimensionChoicesUpdatePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DimensionChoicesUpdatePayload.TYPE,
                (payload, context) -> context.server().execute(
                        () -> DimensionChoicesCommand.apply(context.player(), payload.choices())));

        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(PositionRowsReloadListener.ID,
                new PositionRowsReloadListener());
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(StructureFilesReloadListener.ID,
                new StructureFilesReloadListener());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> PositionRowsSync.sendTo(player));

        OpenMenuTranslation.register();
        AtlasLecternTranslation.register();
        OpenAtlasScreenTranslation.register();
        CreateTranslation.register();
        RailwaysTranslation.register();
        PolymerPacketCarriers.register();
    }
}
