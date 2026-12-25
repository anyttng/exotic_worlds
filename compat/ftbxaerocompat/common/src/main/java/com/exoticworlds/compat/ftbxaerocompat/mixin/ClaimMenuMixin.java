package com.exoticworlds.compat.ftbxaerocompat.mixin;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;
import com.exoticworlds.compat.ftbchunks.FtbChunksInjectionTargets;
import com.exoticworlds.compat.ftbxaerocompat.FtbXaeroFold;

import net.minecraft.world.level.ChunkPos;

import dev.ftb.mods.ftblibrary.math.XZ;

import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;
import xaero.map.gui.MapTileSelection;
import xaero.map.gui.dropdown.rightclick.RightClickOption;

@Mixin(targets = "dev.satherov.ftbxaerocompat.ClaimMenu", remap = false)
public abstract class ClaimMenuMixin {
    @ModifyExpressionValue(method = "addRightClickOptions",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;chunkPosition()Lnet/minecraft/world/level/ChunkPos;"),
            require = 2)
    private static ChunkPos exotic_worlds$anchorPlayerToSelection(ChunkPos player, GuiMap screen,
            ArrayList<RightClickOption> options, MapTileSelection selection, MapProcessor processor) {
        return FtbXaeroFold.playerChunkNearSelection(player, selection);
    }

    @WrapOperation(method = "addRightClickOptions",
            at = {@At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_REGION_FROM_CHUNK),
                    @At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_OF)},
            require = 2)
    private static XZ exotic_worlds$foldSelectedChunkKeys(int chunkX, int chunkZ, Operation<XZ> original) {
        XZ chunk = FtbChunksFold.chunkOf(chunkX, chunkZ);
        return original.call(chunk.x(), chunk.z());
    }
}
