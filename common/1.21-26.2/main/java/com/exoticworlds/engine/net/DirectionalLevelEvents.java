package com.exoticworlds.engine.net;

import net.minecraft.world.level.block.LevelEvent;

final class DirectionalLevelEvents {
    static boolean isCarryingDirection(int type) {
        return switch (type) {
            case LevelEvent.PARTICLES_SHOOT_SMOKE, LevelEvent.PARTICLES_SHOOT_WHITE_SMOKE -> true;
            default -> false;
        };
    }

    private DirectionalLevelEvents() {
    }
}
