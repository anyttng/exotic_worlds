package com.exoticworlds.compat.railways;

import java.util.Map;

import com.exoticworlds.engine.net.TranslationContext;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.network.VarInt;

final class PacketBodyMoves {
    @FunctionalInterface
    interface BodyMove {
        void move(ByteBuf packet, int bodyOffset, TranslationContext context);
    }

    private final Int2ObjectMap<BodyMove> movesByIndex = new Int2ObjectOpenHashMap<>();

    PacketBodyMoves(Map<String, BodyMove> movesByClass, Object2IntMap<? extends Class<?>> indexes) {
        for (Object2IntMap.Entry<? extends Class<?>> entry : indexes.object2IntEntrySet()) {
            BodyMove move = movesByClass.get(entry.getKey().getName());
            if (move != null) {
                this.movesByIndex.put(entry.getIntValue(), move);
            }
        }
    }

    ByteBuf apply(ByteBuf packet, TranslationContext context) {
        ByteBuf read = packet.slice();
        BodyMove move = this.movesByIndex.get(VarInt.read(read));
        if (move == null) {
            return packet;
        }

        int bodyOffset = read.readerIndex();
        ByteBuf moved = Unpooled.copiedBuffer(packet);
        move.move(moved, bodyOffset, context);
        return ByteBufUtil.equals(moved, packet) ? packet : moved;
    }
}
