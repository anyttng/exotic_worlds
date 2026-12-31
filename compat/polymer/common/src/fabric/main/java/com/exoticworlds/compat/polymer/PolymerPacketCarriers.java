package com.exoticworlds.compat.polymer;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.engine.net.PacketCopyCarriers;

import eu.pb4.polymer.core.impl.interfaces.EntityAttachedPacket;
import eu.pb4.polymer.core.impl.interfaces.PossiblyInitialPacket;
import net.minecraft.world.entity.Entity;

public final class PolymerPacketCarriers {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final ModPresence GATE = ModPresence.gate(LOGGER, "[ew/polymer-compat] gate polymer_present")
            .probing("eu/pb4/polymer/core/impl/interfaces/EntityAttachedPacket.class",
                    "eu/pb4/polymer/core/impl/interfaces/PossiblyInitialPacket.class")
            .build();

    public static void register() {
        if (GATE.isAdmitted()) {
            PacketCopyCarriers.register(EntityAttachedPacket.class, PolymerPacketCarriers::carryEntity);
            PacketCopyCarriers.register(PossiblyInitialPacket.class, PolymerPacketCarriers::carryInitial);
        }
    }

    private static void carryEntity(EntityAttachedPacket source, EntityAttachedPacket copy) {
        Entity entity = source.polymer$getEntity();
        if (entity != null) {
            EntityAttachedPacket.setIfEmpty(copy, entity);
        }
    }

    private static void carryInitial(PossiblyInitialPacket source, PossiblyInitialPacket copy) {
        if (source.polymer$getInitial()) {
            copy.polymer$setInitial();
        }
    }

    private PolymerPacketCarriers() {
    }
}
