package com.exoticworlds.compat.ftbchunks;

public final class FtbChunksInjectionTargets {
    public static final String LOCAL_PLAYER_CHUNK_POSITION =
            "Lnet/minecraft/client/player/LocalPlayer;chunkPosition()Lnet/minecraft/world/level/ChunkPos;";

    public static final String XZ_REGION_FROM_CHUNK =
            "Ldev/ftb/mods/ftblibrary/math/XZ;regionFromChunk(II)Ldev/ftb/mods/ftblibrary/math/XZ;";

    public static final String XZ_OF =
            "Ldev/ftb/mods/ftblibrary/math/XZ;of(II)Ldev/ftb/mods/ftblibrary/math/XZ;";

    private FtbChunksInjectionTargets() {
    }
}
