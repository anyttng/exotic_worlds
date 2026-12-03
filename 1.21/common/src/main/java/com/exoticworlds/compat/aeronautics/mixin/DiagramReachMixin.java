package com.exoticworlds.compat.aeronautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import dev.simulated_team.simulated.content.entities.diagram.DiagramEntity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

@Mixin(value = DiagramEntity.class, remap = false)
public class DiagramReachMixin {
    @ModifyVariable(method = "canPlayerUse", at = @At("STORE"), ordinal = 0)
    private AABB exotic_worlds$foldDiagramBox(AABB box, Player player) {
        return FoldedBoxQuery.toward(
                WorldLoopAttachments.getWrappedFoldOfReader(player.level()), player.position(), box);
    }
}
