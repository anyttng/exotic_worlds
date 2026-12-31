package com.exoticworlds.compat.mapstitch.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.mapstitch.MinimapCopyView;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import me.pajic.mapstitch.minimap.MinimapOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

@Mixin(MinimapOverlay.class)
public class MinimapOverlayMixin {
    private static final String VIEW = "Lme/pajic/mapstitch/minimap/MinimapOverlay$MinimapView;";

    private static final String DRAWN_VIEW_ARGS = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;" + VIEW
            + "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;";

    @Coerce
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = VIEW + "of(DDIF)" + VIEW))
    private static Object exotic_worlds$foldView(double centerX, double centerZ, int blocksPerPixel, float rotation,
            Operation<Object> original, @Local MapItemSavedData active) {
        Object view = original.call(centerX, centerZ, blocksPerPixel, rotation);
        ((MinimapCopyView) view).exotic_worlds$setFold(ClientFolds.of(active.dimension));
        return view;
    }

    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lme/pajic/mapstitch/minimap/MinimapOverlay;renderCenteredMaps" + DRAWN_VIEW_ARGS + ")V"))
    private static void exotic_worlds$drawMapCopies(GuiGraphicsExtractor graphics, @Coerce Object view,
            MapItemSavedData active, Operation<Void> original) {
        MinimapCopyView copyView = (MinimapCopyView) view;
        for (WorldCopies.Copy copy : copyView.exotic_worlds$getCopies()) {
            copyView.exotic_worlds$lookAtCopy(copy);
            original.call(graphics, view, active);
        }

        copyView.exotic_worlds$lookAtCopy(null);
    }

    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE",
                    target = "Lme/pajic/mapstitch/minimap/MinimapOverlay;renderMapDecorations" + DRAWN_VIEW_ARGS
                            + "Ljava/util/List;)V",
                    ordinal = 0))
    private static void exotic_worlds$drawDecorationCopies(GuiGraphicsExtractor graphics, @Coerce Object view,
            MapItemSavedData active, List<?> maps, Operation<Void> original) {
        MinimapCopyView copyView = (MinimapCopyView) view;
        for (WorldCopies.Copy copy : copyView.exotic_worlds$getCopies()) {
            copyView.exotic_worlds$lookAtCopy(copy);
            original.call(graphics, view, active, maps);
        }

        copyView.exotic_worlds$lookAtCopy(null);
    }

    @WrapOperation(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getX()I"))
    private static int exotic_worlds$foldedReadoutX(BlockPos pos, Operation<Integer> original) {
        return original.call(ClientFolds.fold(ClientFolds.getCurrent(), pos));
    }

    @WrapOperation(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getZ()I"))
    private static int exotic_worlds$foldedReadoutZ(BlockPos pos, Operation<Integer> original) {
        return original.call(ClientFolds.fold(ClientFolds.getCurrent(), pos));
    }
}
