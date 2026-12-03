package com.exoticworlds.compat.create;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelConnection;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class CreateFactoryPanelFold {
    public static FactoryPanelPosition canonical(@Nullable ServerLevel level, FactoryPanelPosition position) {
        return canonical(WorldLoopAttachments.getFoldOfReader(level), position);
    }

    static FactoryPanelPosition canonical(WorldFold fold, FactoryPanelPosition position) {
        BlockPos canonical = fold.fold(position.pos());
        return canonical.equals(position.pos()) ? position : new FactoryPanelPosition(canonical, position.slot());
    }

    public static void canonicalize(@Nullable ServerLevel level, FactoryPanelBehaviour panel) {
        canonicalizePanels(level, panel.targetedBy);
        canonicalizeLinks(level, panel.targetedByLinks);
        canonicalizeTargets(level, panel.targeting);
    }

    private static void canonicalizePanels(@Nullable ServerLevel level,
            Map<FactoryPanelPosition, FactoryPanelConnection> connections) {
        if (connections.isEmpty()) {
            return;
        }

        Map<FactoryPanelPosition, FactoryPanelConnection> folded = new LinkedHashMap<>(connections.size());
        boolean isMoved = false;
        for (FactoryPanelConnection connection : connections.values()) {
            FactoryPanelPosition from = canonical(level, connection.from);
            isMoved |= !from.equals(connection.from);
            connection.from = from;
            folded.put(from, connection);
        }

        if (isMoved) {
            connections.clear();
            connections.putAll(folded);
        }
    }

    private static void canonicalizeLinks(@Nullable ServerLevel level,
            Map<BlockPos, FactoryPanelConnection> connections) {
        if (connections.isEmpty()) {
            return;
        }

        Map<BlockPos, FactoryPanelConnection> folded = new LinkedHashMap<>(connections.size());
        boolean isMoved = false;
        for (FactoryPanelConnection connection : connections.values()) {
            FactoryPanelPosition from = canonical(level, connection.from);
            isMoved |= !from.equals(connection.from);
            connection.from = from;
            folded.put(from.pos(), connection);
        }

        if (isMoved) {
            connections.clear();
            connections.putAll(folded);
        }
    }

    private static void canonicalizeTargets(@Nullable ServerLevel level, Set<FactoryPanelPosition> targets) {
        if (targets.isEmpty()) {
            return;
        }

        Set<FactoryPanelPosition> folded = new LinkedHashSet<>(targets.size());
        boolean isMoved = false;
        for (FactoryPanelPosition target : targets) {
            FactoryPanelPosition canonical = canonical(level, target);
            isMoved |= !canonical.equals(target);
            folded.add(canonical);
        }

        if (isMoved) {
            targets.clear();
            targets.addAll(folded);
        }
    }

    private CreateFactoryPanelFold() {
    }
}
