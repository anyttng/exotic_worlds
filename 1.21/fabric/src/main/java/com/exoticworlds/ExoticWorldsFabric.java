package com.exoticworlds;

import com.exoticworlds.compat.aeronautics.AeronauticsTranslation;
import com.exoticworlds.compat.cobblemon.CobblemonPackets;
import com.exoticworlds.compat.create.CreateTranslation;
import com.exoticworlds.compat.aeronautics.AeronauticsMod;
import com.exoticworlds.compat.mapatlases.OpenAtlasScreenTranslation;
import com.exoticworlds.compat.moonlight.MoonlightParticles;
import com.exoticworlds.compat.northbound.NorthboundLatitude;
import com.exoticworlds.compat.polymer.PolymerPacketCarriers;
import com.exoticworlds.compat.sable.SableMod;
import com.exoticworlds.compat.supplementaries.SupplementariesPackets;
import com.exoticworlds.compat.vista.VistaPackets;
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
import com.exoticworlds.platform.FabricReloadListener;
import com.exoticworlds.platform.Platforms;
import com.exoticworlds.shape.StartupSetup;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

public class ExoticWorldsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ExoticWorlds.LOGGER.info("Exotic Worlds initializing");
        Platforms.set(new FabricPlatform());
        StartupSetup.registerAll();
        SableMod.register();
        AeronauticsMod.register();
        CreateTranslation.register();
        AeronauticsTranslation.register();
        NorthboundLatitude.register();
        MoonlightParticles.register();
        SupplementariesPackets.register();
        VistaPackets.register();
        CobblemonPackets.register();

        Registry.register(BuiltInRegistries.CHUNK_GENERATOR,
                ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, LegacyGenerators.TOROIDAL_ID),
                LegacyGenerators.TOROIDAL_CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR,
                ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, LegacyGenerators.TOROIDAL_FLAT_ID),
                LegacyGenerators.TOROIDAL_FLAT_CODEC);
        Registry.register(BuiltInRegistries.TRIGGER_TYPES,
                ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, WorldLoopCriteria.CIRCUMNAVIGATE_ID),
                WorldLoopCriteria.CIRCUMNAVIGATE);

        PayloadTypeRegistry.playS2C().register(WrappingSettingsPayload.TYPE, WrappingSettingsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(PositionRowsPayload.TYPE, PositionRowsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ChunkSeatPayload.TYPE, ChunkSeatPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DimensionChoicesPayload.TYPE, DimensionChoicesPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DimensionChoicesUpdatePayload.TYPE,
                DimensionChoicesUpdatePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DimensionChoicesUpdatePayload.TYPE,
                (payload, context) -> context.server().execute(
                        () -> DimensionChoicesCommand.apply(context.player(), payload.choices())));

        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
                new FabricReloadListener(PositionRowsReloadListener.ID, new PositionRowsReloadListener()));
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
                new FabricReloadListener(StructureFilesReloadListener.ID, new StructureFilesReloadListener()));
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> PositionRowsSync.sendTo(player));

        OpenMenuTranslation.register();
        OpenAtlasScreenTranslation.register();
        PolymerPacketCarriers.register();
    }
}
