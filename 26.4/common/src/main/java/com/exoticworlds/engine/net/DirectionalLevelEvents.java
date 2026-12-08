package com.exoticworlds.engine.net;

import net.minecraft.world.level.block.LevelEvent;

final class DirectionalLevelEvents {
    static boolean isCarryingDirection(int type) {
        return switch (type) {
            case LevelEvent.PARTICLES_SHOOT_SMOKE, LevelEvent.PARTICLES_SHOOT_WHITE_SMOKE,
                    LevelEvent.PARTICLES_DESTROY_PROGRESS, LevelEvent.PARTICLES_AND_SOUND_DESTROY_PROGRESS -> true;
            default -> false;
        };
    }

    private DirectionalLevelEvents() {
    }
}
