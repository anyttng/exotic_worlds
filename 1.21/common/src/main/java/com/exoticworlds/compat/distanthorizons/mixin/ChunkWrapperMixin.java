package com.exoticworlds.compat.distanthorizons.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.distanthorizons.DhKeys;
import com.exoticworlds.compat.distanthorizons.DhInjectionTargets;
import com.exoticworlds.compat.distanthorizons.DhLattice;
import com.exoticworlds.compat.distanthorizons.DhRowCopies;
import com.exoticworlds.compat.distanthorizons.DhShapes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.ILevelWrapper;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;

// On 26.x DH ships one ChunkWrapper; on this game line the game is obfuscated, so it ships one per loader, each
// naming the chunk type in that loader's own mapping. Each is unloadable on the other loader, so both are named here
// and only the running loader's copy is ever transformed. The constructor is named in both mappings for the same
// reason GuiMapMixin names its render override twice: with two targets the remapper resolves neither descriptor.
@Mixin(targets = {DhInjectionTargets.CHUNK_WRAPPER_NEOFORGE, DhInjectionTargets.CHUNK_WRAPPER})
public class ChunkWrapperMixin {
    // Mixin refuses a remappable @Shadow on a multi-target mixin; the field is Distant Horizons' own, never remapped.
    @Shadow(remap = false)
    @Final
    private ILevelWrapper wrappedLevel;

    @Unique
    private @Nullable ChunkPos exotic_worlds$foldedPos;

    @WrapOperation(
            method = {
                "<init>(Lnet/minecraft/world/level/chunk/ChunkAccess;"
                        + "Lcom/seibel/distanthorizons/core/wrapperInterfaces/world/ILevelWrapper;)V",
                "<init>(Lnet/minecraft/class_2791;"
                        + "Lcom/seibel/distanthorizons/core/wrapperInterfaces/world/ILevelWrapper;)V"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getPos()Lnet/minecraft/world/level/ChunkPos;"))
    private ChunkPos exotic_worlds$foldedChunkPos(ChunkAccess chunk, Operation<ChunkPos> original) {
        ChunkPos folded = this.exotic_worlds$foldedPos;
        if (folded != null) {
            return folded;
        }

        ChunkPos copy = DhRowCopies.getPendingCopy();
        DhLattice lattice = copy == null ? DhShapes.getClientFrame(this.wrappedLevel) : null;
        if (copy == null && lattice == null) {
            return original.call(chunk);
        }

        folded = copy != null ? copy : DhKeys.foldChunk(lattice, original.call(chunk));
        this.exotic_worlds$foldedPos = folded;
        return folded;
    }
}
