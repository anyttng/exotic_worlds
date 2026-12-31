package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.railwayteam.railways.multiloader.C2SPacket;
import com.railwayteam.railways.multiloader.PacketSet;
import com.railwayteam.railways.multiloader.S2CPacket;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

@Mixin(PacketSet.class)
public interface PacketSetAccessor {
    @Accessor("c2sTypes")
    Object2IntMap<Class<? extends C2SPacket>> exotic_worlds$getC2sTypes();

    @Accessor("s2cTypes")
    Object2IntMap<Class<? extends S2CPacket>> exotic_worlds$getS2cTypes();
}
