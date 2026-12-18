package com.exoticworlds.compat.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.compat.worldgen.terraforged.RtfEntry;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.core.fold.WorldFold;

@Mixin(targets = "raccoonman.reterraforged.world.worldgen.surface.rule.StrataRule$Source", remap = false)
public abstract class StrataRuleSourceMixin {
    @WrapMethod(method = "initBuffer")
    private void exotic_worlds$bindLap(int x, int z, Operation<Void> original) {
        WorldFold fold = RtfEntry.getGenerationFold();
        if (fold == null) {
            original.call(x, z);
            return;
        }

        try (RtfLap.Frame.Scope lap = RtfLap.getFrame().bind(fold)) {
            original.call(RtfEntry.foldX(fold, x, z), RtfEntry.foldZ(fold, z));
        }
    }
}
