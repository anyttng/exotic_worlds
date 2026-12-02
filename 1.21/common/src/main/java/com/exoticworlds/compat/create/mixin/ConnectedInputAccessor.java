package com.exoticworlds.compat.create.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.kinetics.crafter.ConnectedInputHandler;

import net.minecraft.core.BlockPos;

@Mixin(value = ConnectedInputHandler.ConnectedInput.class, remap = false)
public interface ConnectedInputAccessor {
    @Accessor("data")
    List<BlockPos> exotic_worlds$getData();

    @Accessor("isController")
    boolean exotic_worlds$isController();
}
