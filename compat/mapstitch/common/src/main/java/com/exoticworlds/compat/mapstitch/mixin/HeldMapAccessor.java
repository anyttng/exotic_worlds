package com.exoticworlds.compat.mapstitch.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

@Mixin(targets = "me.pajic.mapstitch.worldmap.WorldMapScreen$MapDataWithId")
public interface HeldMapAccessor {
    @Accessor("id")
    MapId exotic_worlds$getId();

    @Accessor("data")
    MapItemSavedData exotic_worlds$getData();
}
