package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.net.PacketTranslatorFixture.BUFFERS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.StreamCodec;

class EnglishFallbackCodecTest {
    private static final String TITLE_KEY = "advancements.exotic_worlds.circumnavigate.title";
    private static final int CAPACITY_BYTES = 256;

    private static final Component SENT = Component.translatable(TITLE_KEY);

    @Test
    void theTrustedCodecCarriesTheEnglishText() {
        assertCarriesEnglish(roundTrip(ComponentSerialization.TRUSTED_STREAM_CODEC, SENT));
    }

    @Test
    void theRegistryCodecCarriesTheEnglishText() {
        assertCarriesEnglish(roundTrip(ComponentSerialization.STREAM_CODEC, SENT));
    }

    @Test
    void theOptionalCodecCarriesTheEnglishText() {
        Optional<Component> received = roundTrip(ComponentSerialization.OPTIONAL_STREAM_CODEC, Optional.of(SENT));

        assertCarriesEnglish(received.orElseThrow());
    }

    @Test
    void theContextFreeCodecCarriesTheEnglishText() {
        ByteBuf buffer = Unpooled.buffer(CAPACITY_BYTES);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buffer, SENT);

        assertCarriesEnglish(ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buffer));
    }

    private static <T> T roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T value) {
        RegistryFriendlyByteBuf buffer = BUFFERS.apply(CAPACITY_BYTES);
        codec.encode(buffer, value);
        return codec.decode(buffer);
    }

    private static void assertCarriesEnglish(Component received) {
        String expected = ((TranslatableContents) EnglishFallbacks.withFallbacks(SENT).getContents()).getFallback();
        assertNotNull(expected);
        assertEquals(expected, ((TranslatableContents) received.getContents()).getFallback());
    }
}
