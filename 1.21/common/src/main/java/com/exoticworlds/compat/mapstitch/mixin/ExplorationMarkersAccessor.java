package com.exoticworlds.compat.mapstitch.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.saveddata.maps.MapDecoration;

@Mixin(targets = "me.pajic.mapstitch.worldmap.WorldMapScreen$MapDecorsWithId")
public interface ExplorationMarkersAccessor {
    @Accessor("decors")
    List<MapDecoration> exotic_worlds$getMarkers();
}
