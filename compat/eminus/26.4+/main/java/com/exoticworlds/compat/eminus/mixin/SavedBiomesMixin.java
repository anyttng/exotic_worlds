package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.eminus.ingest.saved.SavedBiomes;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.compat.eminus.FoldedSectionHeight;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.level.LevelHeightAccessor;

@Mixin(SavedBiomes.class)
public class SavedBiomesMixin implements FoldHolder {
    @Unique
    private volatile WorldFold exotic_worlds$fold = WorldFolds.NOOP;

    @Override
    public WorldFold exotic_worlds$getFold() {
        return exotic_worlds$fold;
    }

    @Override
    public void exotic_worlds$setFold(WorldFold fold) {
        exotic_worlds$fold = fold;
    }

    @ModifyExpressionValue(
            method = "rerunBiomes",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelHeightAccessor;create(II)"
                    + "Lnet/minecraft/world/level/LevelHeightAccessor;", remap = true))
    private LevelHeightAccessor exotic_worlds$bakeUnderTheSavedLevelsFold(LevelHeightAccessor section) {
        return new FoldedSectionHeight(section, exotic_worlds$fold);
    }
}
