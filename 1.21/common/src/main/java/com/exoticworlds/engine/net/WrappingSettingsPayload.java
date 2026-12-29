package com.exoticworlds.engine.net;

import java.util.Optional;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.world.ShapeModel;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record WrappingSettingsPayload(ResourceKey<Level> dimension, Optional<ShapeModel> shape)
        implements CustomPacketPayload {
    private static final String PAYLOAD_ID = "wrapping_settings";

    public static final Type<WrappingSettingsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, PAYLOAD_ID));

    public static final StreamCodec<RegistryFriendlyByteBuf, WrappingSettingsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ResourceKey.streamCodec(Registries.DIMENSION), WrappingSettingsPayload::dimension,
                    ByteBufCodecs.optional(ShapeModel.STREAM_CODEC), WrappingSettingsPayload::shape,
                    WrappingSettingsPayload::new);

    @Override
    public Type<WrappingSettingsPayload> type() {
        return TYPE;
    }
}
