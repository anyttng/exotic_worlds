package com.exoticworlds.compat.journeymap.mixin;

import java.awt.geom.Point2D;
import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.exoticworlds.compat.map.FullscreenZoomFloor;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.journeymap.JourneyMapFold;

import journeymap.api.v2.client.display.Context;
import journeymap.api.v2.client.util.UIState;
import journeymap.client.model.map.MapState;
import journeymap.client.model.map.MapType;
import journeymap.client.model.region.RegionCoord;
import journeymap.client.model.region.RegionImageCache;
import journeymap.client.model.region.RegionImageSet;
import journeymap.client.render.map.RegionTile;
import journeymap.client.render.map.TileGrid;
import journeymap.client.ui.UIManager;
import journeymap.client.ui.minimap.DisplayVars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "journeymap.client.render.map.MapRenderer", remap = false)
public abstract class MapRendererMixin {
    @Unique
    private static final String CENTER = "center(Ljava/io/File;Ljourneymap/client/model/map/MapType;DDI)Z";

    @Unique
    private static final String BLOCK_PIXEL_IN_GRID =
            "getBlockPixelInGrid(Lnet/minecraft/core/BlockPos;)Ljava/awt/geom/Point2D$Double;";

    @Unique
    private static final String BLOCK_COORD_PIXEL_IN_GRID = "getBlockPixelInGrid(DD)Ljava/awt/geom/Point2D$Double;";

    @Unique
    private static final String MOVE = "move(DD)V";

    @Unique
    private static final String RENDER = "render(Lnet/minecraft/client/gui/GuiGraphics;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDFZ)V";

    @Unique
    private static final String LAST_GRID_TOKEN = "Ljourneymap/client/render/map/MapRenderer;lastGridToken:J";

    @Shadow(remap = false)
    protected double centerBlockX;

    @Shadow(remap = false)
    protected double centerBlockZ;

    @Shadow(remap = false)
    protected int zoom;

    @Shadow(remap = false)
    private volatile File worldDir;

    @Shadow(remap = false)
    protected volatile MapState state;

    @Shadow(remap = false)
    @Final
    TileGrid<RegionCoord, RegionTile> regions;

    @Shadow(remap = false)
    public abstract void clear();

    @Shadow(remap = false)
    @Final
    protected Context.UI contextUi;

    @Shadow(remap = false)
    public abstract UIState getUIState();

    @Unique
    private static boolean exotic_worlds$isAnchorPass;

    @Unique
    private @Nullable String exotic_worlds$lastLevelDimension;

    @Unique
    private @Nullable File exotic_worlds$lastWorldDir;

    @Inject(method = CENTER, at = @At("HEAD"))
    private void exotic_worlds$dropTilesOnWorldChange(File worldDir, MapType mapType, double blockX, double blockZ,
            int zoom, CallbackInfoReturnable<Boolean> cir) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        String dimension = level.dimension().location().toString();
        if (JourneyMapFold.shouldDropGrid(exotic_worlds$lastLevelDimension, dimension, exotic_worlds$lastWorldDir, worldDir,
                this.regions.size())) {
            this.clear();
        }

        exotic_worlds$lastLevelDimension = dimension;
        if (worldDir != null) {
            exotic_worlds$lastWorldDir = worldDir;
        }
    }

    @Inject(method = RENDER, at = @At("HEAD"))
    private void exotic_worlds$recordView(CallbackInfo ci) {
        JourneyMapFold.recordView(this.contextUi, this.centerBlockX, this.centerBlockZ, this.regions.size());
    }

    @WrapOperation(
            method = "loadInMemoryRegions",
            at = @At(value = "INVOKE",
                    target = "Ljourneymap/client/model/region/RegionImageCache;getRegionImageSets()Ljava/util/Collection;"))
    private Collection<RegionImageSet> exotic_worlds$onlyThisWorldsRegions(RegionImageCache cache,
            Operation<Collection<RegionImageSet>> original) {
        Collection<RegionImageSet> sets = original.call(cache);
        File dir = this.worldDir;
        if (dir == null) {
            return sets;
        }

        return sets.stream().filter(set -> dir.equals(set.getRegionCoord().worldDir)).toList();
    }

    @WrapMethod(method = CENTER)
    private boolean exotic_worlds$foldCenter(File worldDir, MapType mapType, double blockX, double blockZ, int zoom,
            Operation<Boolean> original) {
        JourneyMapFold.Center center = JourneyMapFold.centerView(this.getUIState().ui, blockX, blockZ, zoom);
        return original.call(worldDir, mapType, center.x(), center.z(), center.zoom());
    }

    @Inject(method = BLOCK_PIXEL_IN_GRID, at = @At("HEAD"))
    private void exotic_worlds$beginAnchorPass(CallbackInfoReturnable<Point2D.Double> cir) {
        exotic_worlds$isAnchorPass = true;
    }

    @Inject(method = BLOCK_PIXEL_IN_GRID, at = @At("RETURN"))
    private void exotic_worlds$endAnchorPass(CallbackInfoReturnable<Point2D.Double> cir) {
        exotic_worlds$isAnchorPass = false;
    }

    @WrapMethod(method = BLOCK_COORD_PIXEL_IN_GRID)
    private Point2D.Double exotic_worlds$seatPixel(double blockX, double blockZ, Operation<Point2D.Double> original) {
        if (exotic_worlds$isAnchorPass) {
            return original.call(blockX, blockZ);
        }

        Vec3 seated = JourneyMapFold.seatPixel(this.centerBlockX, this.centerBlockZ, blockX, blockZ,
                JourneyMapFold.getCopies(this.getUIState().ui));
        return original.call(seated.x, seated.z);
    }

    @ModifyVariable(method = MOVE, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private double exotic_worlds$stopMoveXAtTheEdge(double deltaBlockX) {
        return JourneyMapFold.moveDelta(this.getUIState().ui, Direction.Axis.X, this.centerBlockX, deltaBlockX, this.zoom);
    }

    @ModifyVariable(method = MOVE, at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private double exotic_worlds$stopMoveZAtTheEdge(double deltaBlockZ) {
        return JourneyMapFold.moveDelta(this.getUIState().ui, Direction.Axis.Z, this.centerBlockZ, deltaBlockZ, this.zoom);
    }

    @Inject(method = "updateGrid", at = @At(value = "FIELD", target = LAST_GRID_TOKEN, opcode = Opcodes.PUTFIELD))
    private void exotic_worlds$addTheSeamsFarSide(RegionCoord centerRegion, int gridSize, long token, CallbackInfo ci,
            @Local Set<String> imageFiles) {
        if (imageFiles == null) {
            return;
        }

        for (long region : JourneyMapFold.farSideRegions(imageFiles, centerRegion.regionX, centerRegion.regionZ, gridSize)) {
            RegionCoord coord = RegionCoord.fromRegionPos(this.worldDir, ChunkPos.getX(region), ChunkPos.getZ(region),
                    this.state.getDimension());
            this.regions.putIfAbsent(token, coord, () -> RegionTileAccessor.exotic_worlds$create(coord, this.state));
        }
    }

    @ModifyVariable(method = "setZoom(D)Z", at = @At("HEAD"), argsOnly = true)
    private double exotic_worlds$floorFullscreenZoom(double zoom) {
        return JourneyMapFold.flooredZoom(this.getUIState().ui, zoom);
    }

    @WrapOperation(
            method = RENDER,
            at = @At(
                    value = "INVOKE",
                    target = "Ljourneymap/client/render/map/RegionTile;render(Lnet/minecraft/client/gui/GuiGraphics;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;DDFLjourneymap/client/model/map/MapType;I)V"))
    private void exotic_worlds$renderWrappedCopies(@Coerce Object tile, GuiGraphics graphics, MultiBufferSource buffers,
            double pixelOffsetX, double pixelOffsetZ, float alpha, @Coerce Object mapType, int shaderIndex,
            Operation<Void> original) {
        original.call(tile, graphics, buffers, pixelOffsetX, pixelOffsetZ, alpha, mapType, shaderIndex);
        if (this.contextUi == Context.UI.Webmap) {
            return;
        }

        JourneyMapFold.View view = JourneyMapFold.getView(this.contextUi);
        if (JourneyMapFold.loopedAxes() == 0 || view == null) {
            return;
        }

        Window window = Minecraft.getInstance().getWindow();
        int viewportX = exotic_worlds$viewportPixels(this.contextUi, window.getWidth());
        int viewportZ = exotic_worlds$viewportPixels(this.contextUi, window.getHeight());
        int[] spanX = JourneyMapFold.viewSpanBlocks(view.centerX(), viewportX, this.zoom);
        int[] spanZ = JourneyMapFold.viewSpanBlocks(view.centerZ(), viewportZ, this.zoom);
        List<WorldCopies.Copy> drawn = JourneyMapFold.drawnCopies(view.tiles(), spanX, spanZ,
                JourneyMapFold.getCopies(this.contextUi));
        JourneyMapFold.recordCopies(this.contextUi, drawn);
        RegionCoord region = ((RegionTile) tile).getRegionCoord();
        List<WorldCopies.Copy> copies = JourneyMapFold.tileCopies(drawn,
                region.regionX * FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS,
                region.regionZ * FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS,
                FullscreenZoomFloor.JOURNEYMAP_REGION_BLOCKS, spanX, spanZ);
        double pixelsPerBlock = JourneyMapFold.pixelsPerBlock(this.zoom);
        for (WorldCopies.Copy copy : copies) {
            original.call(tile, graphics, buffers, pixelOffsetX + copy.dx() * pixelsPerBlock,
                    pixelOffsetZ + copy.dz() * pixelsPerBlock, alpha, mapType, shaderIndex);
        }
    }

    @Unique
    private static int exotic_worlds$viewportPixels(Context.UI context, int windowPixels) {
        if (context != Context.UI.Minimap) {
            return windowPixels;
        }

        DisplayVars displayVars = UIManager.INSTANCE.getMiniMap().getDisplayVars();
        return displayVars == null
                ? windowPixels
                : (int) Math.ceil(Math.hypot(displayVars.minimapWidth, displayVars.minimapHeight));
    }
}
