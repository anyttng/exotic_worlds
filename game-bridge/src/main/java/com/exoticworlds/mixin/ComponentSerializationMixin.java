package com.exoticworlds.mixin;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.net.EnglishFallbacks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;

@Mixin(ComponentSerialization.class)
public class ComponentSerializationMixin {
    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/codec/ByteBufCodecs;fromCodecWithRegistries(Lcom/mojang/serialization/Codec;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static StreamCodec<RegistryFriendlyByteBuf, Component> exotic_worlds$fillFallbacksOnSend(
            StreamCodec<RegistryFriendlyByteBuf, Component> original) {
        return original.map(Function.identity(), EnglishFallbacks::withFallbacks);
    }

    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/codec/ByteBufCodecs;fromCodecWithRegistriesTrusted(Lcom/mojang/serialization/Codec;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static StreamCodec<RegistryFriendlyByteBuf, Component> exotic_worlds$fillTrustedFallbacksOnSend(
            StreamCodec<RegistryFriendlyByteBuf, Component> original) {
        return original.map(Function.identity(), EnglishFallbacks::withFallbacks);
    }

    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/codec/ByteBufCodecs;fromCodecTrusted(Lcom/mojang/serialization/Codec;)Lnet/minecraft/network/codec/StreamCodec;"))
    private static StreamCodec<ByteBuf, Component> exotic_worlds$fillContextFreeFallbacksOnSend(
            StreamCodec<ByteBuf, Component> original) {
        return original.map(Function.identity(), EnglishFallbacks::withFallbacks);
    }
}
