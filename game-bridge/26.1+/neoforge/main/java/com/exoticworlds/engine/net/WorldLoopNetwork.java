package com.exoticworlds.engine.net;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.engine.client.WorldLoopClientNetwork;
import com.exoticworlds.engine.gen.DimensionChoicesCommand;
import com.exoticworlds.engine.gen.structure.StructureFilesReloadListener;

import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = ExoticWorlds.MODID)
public final class WorldLoopNetwork {
    private static final String PROTOCOL_VERSION = "2";

    @SubscribeEvent
    @SuppressWarnings("FutureReturnValueIgnored")
    static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION).optional();
        registrar.playToClient(
                WrappingSettingsPayload.TYPE,
                WrappingSettingsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WorldLoopClientNetwork.setDimensionShape(payload.dimension(), payload.shape())));
        registrar.playToClient(
                PositionRowsPayload.TYPE,
                PositionRowsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WorldLoopClientNetwork.declarePositionRows(payload)));
        registrar.playToClient(
                ChunkSeatPayload.TYPE,
                ChunkSeatPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WorldLoopClientNetwork.recordChunkSeat(payload)));
        registrar.playToClient(
                DimensionChoicesPayload.TYPE,
                DimensionChoicesPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WorldLoopClientNetwork.openDimensionChoices(payload)));
        registrar.playToServer(
                DimensionChoicesUpdatePayload.TYPE,
                DimensionChoicesUpdatePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> DimensionChoicesCommand.apply((ServerPlayer) context.player(), payload.choices())));
    }

    @SubscribeEvent
    static void onAddServerReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(PositionRowsReloadListener.ID, new PositionRowsReloadListener());
        event.addListener(StructureFilesReloadListener.ID, new StructureFilesReloadListener());
    }

    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(PositionRowsSync::sendTo);
    }

    private WorldLoopNetwork() {
    }
}
