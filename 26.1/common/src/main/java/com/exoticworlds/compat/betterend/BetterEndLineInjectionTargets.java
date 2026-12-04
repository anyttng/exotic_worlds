package com.exoticworlds.compat.betterend;

import com.exoticworlds.compat.wover.WoverInjectionTargets;

public final class BetterEndLineInjectionTargets {
    public static final String END_TUNNEL_CARVER_CARVE =
            "carve(Lnet/minecraft/world/level/levelgen/carver/CarvingContext;"
            + "Lorg/betterx/betterend/world/carvers/EndTunnelCarverConfiguration;"
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;Ljava/util/function/Function;"
            + "Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/Aquifer;"
            + "Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/chunk/CarvingMask;)Z";

    public static final String BETTERX_SPLIT_NOISE_READ = WoverInjectionTargets.GET_NUMBER;

    public static final String AMBERTATION_SPLIT_NOISE_READ = WoverInjectionTargets.SURFACE_RULES_GET_NUMBER;

    private BetterEndLineInjectionTargets() {
    }
}
