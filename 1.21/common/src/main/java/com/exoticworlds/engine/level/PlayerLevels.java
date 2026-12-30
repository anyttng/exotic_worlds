package com.exoticworlds.engine.level;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerLevels {
    public static ServerLevel getServerLevel(ServerPlayer player) {
        return player.serverLevel();
    }

    private PlayerLevels() {
    }
}
