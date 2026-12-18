package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.net.PacketTranslatorFixture.context;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.resources.ResourceLocation;

class PacketCopyCarriersTest {
    private static final String TAG = "attached";

    private static final List<AttachedTag> CARRIED_ONTO = new ArrayList<>();

    interface AttachedTag {
        @Nullable String getTag();

        void setTag(@Nullable String tag);
    }

    abstract static class TaggedProbePacket implements Packet<ClientGamePacketListener>, AttachedTag {
        private @Nullable String tag;

        @Override
        public @Nullable String getTag() {
            return tag;
        }

        @Override
        public void setTag(@Nullable String tag) {
            this.tag = tag;
        }

        @Override
        public void handle(ClientGamePacketListener listener) {
        }
    }

    static final class CopiedProbePacket extends TaggedProbePacket {
        static final PacketType<CopiedProbePacket> TYPE = probeType("copied_carry_probe");

        @Override
        public PacketType<CopiedProbePacket> type() {
            return TYPE;
        }
    }

    static final class KeptProbePacket extends TaggedProbePacket {
        static final PacketType<KeptProbePacket> TYPE = probeType("kept_carry_probe");

        @Override
        public PacketType<KeptProbePacket> type() {
            return TYPE;
        }
    }

    static final class SplitProbePacket extends TaggedProbePacket {
        static final PacketType<SplitProbePacket> TYPE = probeType("split_carry_probe");

        @Override
        public PacketType<SplitProbePacket> type() {
            return TYPE;
        }
    }

    private static <P extends Packet<ClientGamePacketListener>> PacketType<P> probeType(String path) {
        return new PacketType<>(PacketFlow.CLIENTBOUND,
                ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, path));
    }

    @BeforeAll
    static void registerTheProbeRewritersAndTheirCarrier() {
        PacketTranslator.registerClientboundPacketRewriter(CopiedProbePacket.class,
                (packet, translationContext) -> new CopiedProbePacket());
        PacketTranslator.registerClientboundPacketRewriter(KeptProbePacket.class,
                (packet, translationContext) -> packet);
        PacketTranslator.registerClientboundPacketRewriter(SplitProbePacket.class,
                (packet, translationContext) -> new ClientboundBundlePacket(
                        List.of(new SplitProbePacket(), new SplitProbePacket())));
        PacketCopyCarriers.register(AttachedTag.class, (source, copy) -> {
            copy.setTag(source.getTag());
            CARRIED_ONTO.add(copy);
        });
    }

    @BeforeEach
    void forgetTheCarries() {
        CARRIED_ONTO.clear();
    }

    @Test
    void aRewrittenCopyTakesTheStateOfItsSource() {
        CopiedProbePacket source = tagged(new CopiedProbePacket());

        Packet<?> translated = PacketTranslator.toClient(source, context());

        assertNotSame(source, translated);
        assertEquals(TAG, ((AttachedTag) translated).getTag());
        assertEquals(List.of(translated), CARRIED_ONTO);
    }

    @Test
    void aPacketReturnedAsItWasRunsNoCarrier() {
        KeptProbePacket source = tagged(new KeptProbePacket());

        assertSame(source, PacketTranslator.toClient(source, context()));
        assertEquals(List.of(), CARRIED_ONTO);
    }

    @Test
    void everyCopyOfABundleSplitFromOnePacketTakesTheStateOfItsSource() {
        ClientboundBundlePacket copies =
                (ClientboundBundlePacket) PacketTranslator.toClient(tagged(new SplitProbePacket()), context());

        List<AttachedTag> splitCopies = new ArrayList<>();
        copies.subPackets().forEach(copy -> splitCopies.add((AttachedTag) copy));
        assertEquals(splitCopies, CARRIED_ONTO);
        splitCopies.forEach(copy -> assertEquals(TAG, copy.getTag()));
    }

    @Test
    void aCopyInsideABundleTakesTheStateOfItsSource() {
        CopiedProbePacket source = tagged(new CopiedProbePacket());

        ClientboundBundlePacket translated = (ClientboundBundlePacket) PacketTranslator.toClient(
                new ClientboundBundlePacket(List.of(source)), context());

        Packet<?> copy = translated.subPackets().iterator().next();
        assertNotSame(source, copy);
        assertEquals(TAG, ((AttachedTag) copy).getTag());
    }

    private static <P extends TaggedProbePacket> P tagged(P packet) {
        packet.setTag(TAG);
        return packet;
    }
}
