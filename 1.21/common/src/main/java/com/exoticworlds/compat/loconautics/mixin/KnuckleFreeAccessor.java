package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(targets = "com.lycoris.loconautics.content.knuckle.KnuckleConnectionManager$Free", remap = false)
public interface KnuckleFreeAccessor {
    @Accessor("sub")
    ServerSubLevel exotic_worlds$getBody();
}
