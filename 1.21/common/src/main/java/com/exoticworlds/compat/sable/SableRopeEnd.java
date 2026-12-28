package com.exoticworlds.compat.sable;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;

public record SableRopeEnd(@Nullable UUID body, BlockPos block) {
}
