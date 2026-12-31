package com.exoticworlds.compat.distanthorizons.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.distanthorizons.DhInjectionTargets;
import com.exoticworlds.compat.distanthorizons.DhMovableStructure;

@Mixin(targets = {DhInjectionTargets.ROUGH_STRUCTURE_NEOFORGE, DhInjectionTargets.ROUGH_STRUCTURE}, remap = false)
public class DhRoughStructureMixin implements DhMovableStructure, Cloneable {
    @Unique
    private int exotic_worlds$dx;

    @Unique
    private int exotic_worlds$dz;

    @Override
    public Object exotic_worlds$movedBy(int dx, int dz) {
        try {
            DhRoughStructureMixin moved = (DhRoughStructureMixin) super.clone();
            moved.exotic_worlds$dx = dx;
            moved.exotic_worlds$dz = dz;
            return moved;
        } catch (CloneNotSupportedException impossible) {
            throw new AssertionError(impossible);
        }
    }

    @ModifyVariable(method = {"getBlockColumn", "getAdjustedYAboveSurface"}, at = @At("HEAD"), argsOnly = true,
            ordinal = 0)
    private int exotic_worlds$ownBlockX(int blockX) {
        return blockX - this.exotic_worlds$dx;
    }

    @ModifyVariable(method = {"getBlockColumn", "getAdjustedYAboveSurface"}, at = @At("HEAD"), argsOnly = true,
            ordinal = 1)
    private int exotic_worlds$ownBlockZ(int blockZ) {
        return blockZ - this.exotic_worlds$dz;
    }
}
