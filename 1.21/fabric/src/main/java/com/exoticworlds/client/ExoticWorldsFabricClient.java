package com.exoticworlds.client;

import com.exoticworlds.engine.client.WorldLoopClientNetwork;
import com.exoticworlds.engine.net.ChunkSeatPayload;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.PositionRowsPayload;
import com.exoticworlds.engine.net.WrappingSettingsPayload;
import com.exoticworlds.platform.Platforms;
import com.exoticworlds.settings.SettingsService;
import com.exoticworlds.shape.cuboid.stretch.client.StretchShaders;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;

public class ExoticWorldsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SettingsService.set(SettingsService.load(Platforms.get().configDir()));

        ClientPlayNetworking.registerGlobalReceiver(WrappingSettingsPayload.TYPE,
                (payload, context) -> context.client().execute(() -> WorldLoopClientNetwork.setDimensionShape(payload.dimension(), payload.shape())));
        ClientPlayNetworking.registerGlobalReceiver(PositionRowsPayload.TYPE,
                (payload, context) -> context.client().execute(() -> WorldLoopClientNetwork.declarePositionRows(payload)));
        ClientPlayNetworking.registerGlobalReceiver(ChunkSeatPayload.TYPE,
                (payload, context) -> context.client().execute(() -> WorldLoopClientNetwork.recordChunkSeat(payload)));
        ClientPlayNetworking.registerGlobalReceiver(DimensionChoicesPayload.TYPE,
                (payload, context) -> context.client().execute(() -> WorldLoopClientNetwork.openDimensionChoices(payload)));
        CoreShaderRegistrationCallback.EVENT.register(context -> StretchShaders.registerAll(
                (id, onLoaded) -> context.register(id, DefaultVertexFormat.BLOCK, onLoaded)));
    }
}
