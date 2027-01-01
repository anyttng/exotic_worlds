package com.exoticworlds.compat.embersatlas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.EmbersAtlasLineInjectionTargets;
import com.exoticworlds.compat.embersatlas.WorldMapFrame;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.SeamLine;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(WorldMapScreen.class)
public abstract class WorldMapEdgeMixin {
    private static final int LINE_PIXELS = 1;

    @Shadow
    private static double camX;

    @Shadow
    private static double camZ;

    @Shadow
    private static float zoom;

    @Shadow
    private MapWorld map() {
        throw new AssertionError();
    }

    @Shadow
    private double toScreenX(double worldX) {
        throw new AssertionError();
    }

    @Shadow
    private double toScreenZ(double worldZ) {
        throw new AssertionError();
    }

    @Inject(method = EmbersAtlasLineInjectionTargets.RENDER, at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/ClientSlimeChunks;shown(Lnet/minecraft/resources/Identifier;)Z"))
    private void exotic_worlds$drawWorldEdge(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor graphics) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null || !MapCopies.of(fold).isDrawingSeamLines()) {
            return;
        }

        Screen screen = (Screen) (Object) this;
        WorldMapFrame view = WorldMapFrame.of(camX, camZ, screen.width, screen.height, zoom);
        int originX = (int) Math.round(toScreenX(0.0));
        int originY = (int) Math.round(toScreenZ(0.0));
        for (WorldCopies.Edge edge : WorldCopies.seams(fold, view.getMinX(), view.getMinZ(), view.getMaxX(),
                view.getMaxZ())) {
            SeamLine.of(edge, originX, originY, zoom).fill(graphics, LINE_PIXELS);
        }
    }
}
