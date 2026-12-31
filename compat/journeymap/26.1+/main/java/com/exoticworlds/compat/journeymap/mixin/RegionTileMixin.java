package com.exoticworlds.compat.journeymap.mixin;

import java.awt.geom.Rectangle2D;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.exoticworlds.compat.map.FullscreenZoomFloor;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.journeymap.JourneyMapFold;
import com.exoticworlds.compat.journeymap.JourneyMapView;
import com.exoticworlds.compat.journeymap.RegionTileCopies;

import journeymap.client.model.region.RegionCoord;
import journeymap.client.ui.UIManager;
import journeymap.client.ui.minimap.DisplayVars;
import net.minecraft.client.Minecraft;

@Mixin(targets = "journeymap.client.render.map.RegionTile", remap = false)
public abstract class RegionTileMixin implements RegionTileCopies {
    @Unique
    private static final double[][] EXOTIC_WORLDS$NONE = new double[0][];

    @Shadow(remap = false)
    public abstract RegionCoord getRegionCoord();

    @Shadow(remap = false)
    private int zoom;

    @WrapOperation(method = "setPosition",
            at = @At(value = "INVOKE", target = "Ljava/awt/geom/Rectangle2D$Double;contains(DD)Z"))
    private boolean exotic_worlds$showTilesWhoseCopyMeetsTheGrid(Rectangle2D.Double regionBounds, double regionX,
            double regionZ, Operation<Boolean> original) {
        return original.call(regionBounds, regionX, regionZ)
                || (JourneyMapFold.isActive()
                        && JourneyMapFold.isRegionInView(regionBounds, (int) regionX, (int) regionZ));
    }

    @Override
    public double[][] exotic_worlds$recordTileCopies(JourneyMapView ui) {
        JourneyMapFold.View view = JourneyMapFold.getView(ui);
        if (JourneyMapFold.loopedAxes() == 0 || view == null) {
            return EXOTIC_WORLDS$NONE;
        }

        Window window = Minecraft.getInstance().getWindow();
        int viewportX = exotic_worlds$viewportPixels(ui, window.getWidth());
        int viewportZ = exotic_worlds$viewportPixels(ui, window.getHeight());
        int[] spanX = JourneyMapFold.viewSpanBlocks(view.centerX(), viewportX, this.zoom);
        int[] spanZ = JourneyMapFold.viewSpanBlocks(view.centerZ(), viewportZ, this.zoom);
        List<WorldCopies.Copy> drawn = JourneyMapFold.drawnCopies(view.tiles(), spanX, spanZ,
                JourneyMapFold.getCopies(ui));
        JourneyMapFold.recordCopies(ui, drawn);
        RegionCoord region = this.getRegionCoord();
        List<WorldCopies.Copy> copies = JourneyMapFold.tileCopies(drawn,
                region.regionX * FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS,
                region.regionZ * FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS,
                FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS, spanX, spanZ);
        double pixelsPerBlock = JourneyMapFold.pixelsPerBlock(this.zoom);
        double[][] offsets = new double[copies.size()][];
        for (int i = 0; i < offsets.length; i++) {
            WorldCopies.Copy copy = copies.get(i);
            offsets[i] = new double[] {copy.dx() * pixelsPerBlock, copy.dz() * pixelsPerBlock};
        }

        return offsets;
    }

    @Unique
    private static int exotic_worlds$viewportPixels(JourneyMapView ui, int windowPixels) {
        if (ui != JourneyMapView.MINIMAP) {
            return windowPixels;
        }

        DisplayVars displayVars = UIManager.INSTANCE.getMiniMap().getDisplayVars();
        return displayVars == null
                ? windowPixels
                : (int) Math.ceil(Math.hypot(displayVars.getMinimapWidth(), displayVars.getMinimapHeight()));
    }
}
