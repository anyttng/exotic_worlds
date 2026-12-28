package com.exoticworlds.compat.aeronautics;

import java.util.Collection;
import java.util.List;

import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerLevelRopeManager;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;

import net.minecraft.server.level.ServerLevel;

final class SimulatedRopes {
    static Collection<ServerRopeStrand> getStrands(ServerLevel level) {
        ServerLevelRopeManager manager = ServerLevelRopeManager.getOrCreate(level);
        return manager == null ? List.of() : manager.getAllStrands();
    }

    private SimulatedRopes() {
    }
}
