package com.exoticworlds.compat.ftbchunks.mixin;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.SeamLine;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold.SeamView;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold.TileBlit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.MapTileWidget;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.GuiHelper;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.ui.Widget;

@Mixin(value = RegionMapPanel.class, remap = false)
public abstract class RegionMapPanelMixin extends Panel {
    // MapTileWidget.draw switches to linear filtering once a tile is narrower than 512 window pixels.
    @Unique
    private static final double LINEAR_FILTER_BELOW_PIXELS = 512.0;

    @Unique
    private static final int SEAM_LINE_WIDTH_PIXELS = 1;

    @Shadow
    @Final
    LargeMapScreen largeMap;

    @Shadow
    int regionMinX;

    @Shadow
    int regionMinZ;

    @Shadow
    int blockX;

    @Unique
    private @Nullable SeamView exotic_worlds$seamView;

    protected RegionMapPanelMixin(Panel panel) {
        super(panel);
    }

    @Inject(method = "draw", at = @At("HEAD"))
    private void exotic_worlds$stopScrollAtTheEdge(GuiGraphics graphics, Theme theme, int x, int y, int w, int h,
            CallbackInfo ci) {
        ResourceKey<Level> dimension = this.largeMap.currentDimension();
        if (MapCopies.of(ClientFolds.of(dimension)) != MapCopies.SINGLE) {
            return;
        }

        RegionMapPanel panel = (RegionMapPanel) (Object) this;
        int tilePixels = this.largeMap.getRegionTileSize();
        panel.setScrollX(FtbChunksFold.clampScroll(dimension, Direction.Axis.X, panel.getScrollX(), this.regionMinX,
                tilePixels, panel.width));
        panel.setScrollY(FtbChunksFold.clampScroll(dimension, Direction.Axis.Z, panel.getScrollY(), this.regionMinZ,
                tilePixels, panel.height));
    }

    @WrapOperation(method = "draw",
            at = @At(value = "INVOKE",
                    target = "Ldev/ftb/mods/ftblibrary/ui/Panel;draw(Lnet/minecraft/client/gui/GuiGraphics;"
                            + "Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V"))
    private void exotic_worlds$drawWrappedCopies(RegionMapPanel panel, GuiGraphics graphics, Theme theme, int x, int y,
            int w, int h, Operation<Void> original) {
        ResourceKey<Level> dimension = this.largeMap.currentDimension();
        int loopedAxes = FtbChunksFold.loopedAxes(dimension);
        if (loopedAxes == 0) {
            exotic_worlds$seamView = null;
            original.call(panel, graphics, theme, x, y, w, h);
            return;
        }

        int tilePixels = this.largeMap.getRegionTileSize();
        panel.setOffset(true);
        double pixelsPerBlock = tilePixels / (double) FtbChunksFold.REGION_BLOCKS;
        int originX = panel.getX() - this.regionMinX * tilePixels;
        int originY = panel.getY() - this.regionMinZ * tilePixels;
        MapCopies mapCopies = MapCopies.of(ClientFolds.of(dimension));
        List<WorldCopies.Copy> copies = FtbChunksFold.drawnCopies(dimension,
                Mth.floor((x - originX) / pixelsPerBlock), Mth.floor((y - originY) / pixelsPerBlock),
                Mth.ceil((x + w - originX) / pixelsPerBlock), Mth.ceil((y + h - originY) / pixelsPerBlock), mapCopies);

        // Copies draw before the canonical pass, which draws the icons, so an icon on the seam stays above them.
        boolean shouldScissor = panel.getOnlyRenderWidgetsInside();
        if (shouldScissor) {
            GuiHelper.pushScissor(panel.getWindow(), x, y, w, h);
        }

        for (WorldCopies.Copy copy : copies) {
            if (copy.isIdentity()) {
                continue;
            }

            exotic_worlds$blitCopy(panel, graphics, x, y, w, h,
                    (int) Math.round(copy.dx() * pixelsPerBlock), (int) Math.round(copy.dz() * pixelsPerBlock));
        }

        if (shouldScissor) {
            GuiHelper.popScissor(panel.getWindow());
        }

        panel.setOffset(false);
        FtbChunksFold.recordLargeMapCopies(dimension, copies);

        exotic_worlds$seamView = !mapCopies.isDrawingSeamLines()
                ? null
                : new SeamView(originX, originY, tilePixels, x, y, w, h);
        original.call(panel, graphics, theme, x, y, w, h);
    }

    @Override
    public void drawOffsetBackground(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        super.drawOffsetBackground(graphics, theme, x, y, w, h);
        SeamView view = exotic_worlds$seamView;
        if (view == null) {
            return;
        }

        for (SeamLine line : FtbChunksFold.seamLines(this.largeMap.currentDimension(), view)) {
            line.fill(graphics, SEAM_LINE_WIDTH_PIXELS);
        }
    }

    @Unique
    private static void exotic_worlds$blitCopy(RegionMapPanel panel, GuiGraphics graphics, int viewX, int viewY,
            int viewWidth, int viewHeight, int offsetX, int offsetY) {
        for (Widget widget : panel.getWidgets()) {
            if (!(widget instanceof MapTileWidget tile)) {
                continue;
            }

            // The id call uploads a pending image and sets the loaded flag, so it precedes the check, as in MapTileWidget.draw.
            int id = tile.region.getRenderedMapImageTextureId();
            if (!tile.region.isMapImageLoaded()) {
                continue;
            }

            TileBlit blit = FtbChunksFold.worldPartOf(tile.region.dimension.dimension, tile.region.pos.x(),
                    tile.region.pos.z(),
                    tile.getX() + offsetX, tile.getY() + offsetY, tile.width, tile.height);
            if (blit == null || blit.x() + blit.width() <= viewX || blit.x() >= viewX + viewWidth
                    || blit.y() + blit.height() <= viewY || blit.y() >= viewY + viewHeight) {
                continue;
            }

            RenderSystem.bindTextureForSetup(id);
            int filter = tile.width * Minecraft.getInstance().getWindow().getGuiScale() < LINEAR_FILTER_BELOW_PIXELS
                    ? GL11.GL_LINEAR
                    : GL11.GL_NEAREST;
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
            RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
            RenderSystem.setShaderTexture(0, id);
            GuiHelper.drawTexturedRect(graphics, blit.x(), blit.y(), blit.width(), blit.height(), Color4I.WHITE,
                    blit.u0(), blit.v0(), blit.u1(), blit.v1());
        }
    }

    @ModifyExpressionValue(method = "draw",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;floor(D)I", ordinal = 1))
    private int exotic_worlds$foldPick(int blockZ) {
        BlockPos folded = FtbChunksFold.foldBlock(this.largeMap.currentDimension(), this.blockX, blockZ);
        this.blockX = folded.getX();
        return folded.getZ();
    }
}
