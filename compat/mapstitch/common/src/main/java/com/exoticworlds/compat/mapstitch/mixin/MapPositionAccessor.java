package com.exoticworlds.compat.mapstitch.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "me.pajic.mapstitch.detail.DetailTextures$MapPosition")
public interface MapPositionAccessor {
    @Accessor("dimension")
    Object exotic_worlds$getDimension();

    @Accessor("scale")
    int exotic_worlds$getScale();

    @Accessor("x")
    int exotic_worlds$getX();

    @Accessor("z")
    int exotic_worlds$getZ();
}
