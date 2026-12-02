package com.exoticworlds.compat.mapatlases.mixin;

import java.util.List;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.compat.map.AtlasPointSeat;
import com.exoticworlds.compat.map.AtlasSeamLines;
import com.exoticworlds.compat.map.AtlasTileCopies;
import com.exoticworlds.compat.map.AtlasTileMemo;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import pepjebs.mapatlases.client.AbstractAtlasDisplay;
import pepjebs.mapatlases.utils.AtlasMap;

@Mixin(AbstractAtlasDisplay.class)
public abstract class AbstractAtlasDisplayMixin {
    @Unique
    private static final float SEAM_LINE_DEPTH = -1.0F;

    @Shadow
    protected int mapBlocksSize;

    @Shadow
    private Matrix4f drawMap(Player player, PoseStack poseStack, MultiBufferSource.BufferSource buffers, int ix,
            int iy, AtlasMap state, int light) {
        throw new AssertionError();
    }

    @Unique
    private @Nullable WorldFold exotic_worlds$copyFold;

    @Unique
    private @Nullable WorldFold exotic_worlds$seamFold;

    @Unique
    private @Nullable GuiGraphics exotic_worlds$graphics;

    @Unique
    private final AtlasTileMemo exotic_worlds$tileMemo = new AtlasTileMemo();

    @Unique
    private int exotic_worlds$gridCenterX;

    @Unique
    private int exotic_worlds$gridCenterZ;

    @Unique
    private AtlasTileCopies.@Nullable TileCenter exotic_worlds$drawnShiftedCopy;

    @Inject(method = "drawAtlas", at = @At("HEAD"))
    private void exotic_worlds$resolveFold(CallbackInfo ci, @Local(argsOnly = true) GuiGraphics graphics) {
        this.exotic_worlds$graphics = graphics;
        if ((Object) this instanceof MapWidgetAccessor widget) {
            WorldFold fold = ClientFolds.of(widget.exotic_worlds$getMapScreen().getSelectedSlice().dimension());
            MapCopies copies = MapCopies.getCurrent();
            this.exotic_worlds$copyFold = copies == MapCopies.SINGLE ? null : fold;
            this.exotic_worlds$seamFold = copies.isDrawingSeamLines() ? fold : null;
        } else {
            this.exotic_worlds$copyFold = ClientFolds.getCurrent();
            this.exotic_worlds$seamFold = null;
        }
    }

    @Inject(method = "drawAtlas", at = @At("RETURN"))
    private void exotic_worlds$releaseGraphics(CallbackInfo ci) {
        this.exotic_worlds$graphics = null;
    }

    @Inject(
            method = "drawAtlas",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V",
                    shift = At.Shift.AFTER))
    private void exotic_worlds$recordGridCenter(CallbackInfo ci, @Local ColumnPos centerMap) {
        this.exotic_worlds$gridCenterX = centerMap.x();
        this.exotic_worlds$gridCenterZ = centerMap.z();
    }

    @Inject(
            method = "drawAtlas",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V",
                    shift = At.Shift.AFTER))
    private void exotic_worlds$drawShiftedCopies(CallbackInfo ci, @Local(argsOnly = true) float zoomLevelDim,
            @Local(argsOnly = true, ordinal = 4) int light, @Local Player player, @Local ColumnPos centerMap,
            @Local PoseStack poseStack, @Local MultiBufferSource.BufferSource buffers) {
        AbstractAtlasDisplay display = (AbstractAtlasDisplay) (Object) this;
        List<AtlasTileCopies.Placed<AtlasMap>> placed = AtlasTileCopies.shifted(this.exotic_worlds$copyFold,
                new AtlasTileCopies.TileCenter(centerMap.x(), centerMap.z()), Mth.ceil(zoomLevelDim),
                this.mapBlocksSize, display::getMapWithCenter);
        float blocksPerPixel = (float) this.mapBlocksSize / AtlasTileCopies.MAP_PIXELS;
        try {
            for (AtlasTileCopies.Placed<AtlasMap> copy : placed) {
                this.exotic_worlds$drawnShiftedCopy = copy.at();
                poseStack.pushPose();
                poseStack.translate((copy.at().x() - centerMap.x()) / blocksPerPixel,
                        (copy.at().z() - centerMap.z()) / blocksPerPixel, 0.0F);
                this.drawMap(player, poseStack, buffers, 0, 0, copy.map(), light);
                poseStack.popPose();
            }
        } finally {
            this.exotic_worlds$drawnShiftedCopy = null;
        }
    }

    @WrapOperation(
            method = "drawAtlas",
            at = @At(value = "INVOKE",
                    target = "Lpepjebs/mapatlases/client/AbstractAtlasDisplay;getMapWithCenter(II)Lpepjebs/mapatlases/utils/AtlasMap;"))
    private @Nullable AtlasMap exotic_worlds$mapAtAnyCopy(AbstractAtlasDisplay display, int centerX, int centerZ,
            Operation<AtlasMap> original) {
        for (AtlasTileCopies.TileCenter copy : this.exotic_worlds$tileMemo.copies(this.exotic_worlds$copyFold,
                centerX, centerZ, this.mapBlocksSize)) {
            @Nullable AtlasMap map = original.call(display, copy.x(), copy.z());
            if (map != null) {
                return map;
            }
        }

        return null;
    }

    @Inject(
            method = "drawMap",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void exotic_worlds$drawSeamLines(CallbackInfoReturnable<Matrix4f> cir,
            @Local(argsOnly = true) PoseStack poseStack,
            @Local(argsOnly = true, ordinal = 0) int row, @Local(argsOnly = true, ordinal = 1) int column) {
        GuiGraphics graphics = this.exotic_worlds$graphics;
        if (this.exotic_worlds$seamFold == null || graphics == null) {
            return;
        }

        AtlasTileCopies.TileCenter tile = this.exotic_worlds$drawnShiftedCopy != null
                ? this.exotic_worlds$drawnShiftedCopy
                : new AtlasTileCopies.TileCenter(this.exotic_worlds$gridCenterX + column * this.mapBlocksSize,
                        this.exotic_worlds$gridCenterZ + row * this.mapBlocksSize);
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, SEAM_LINE_DEPTH);
        AtlasSeamLines.draw(graphics, this.exotic_worlds$tileMemo.seamLines(this.exotic_worlds$seamFold, tile.x(),
                tile.z(), this.mapBlocksSize));
        poseStack.popPose();
    }

    @ModifyExpressionValue(
            method = "replacePlayerMarkers",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getX()D"))
    private double exotic_worlds$playerXOnMap(double x, @Local(argsOnly = true) MapItemSavedData data,
            @Local(ordinal = 1) Player shown) {
        return exotic_worlds$seatedOnMap(data, x, shown.getZ()).x;
    }

    @ModifyExpressionValue(
            method = "replacePlayerMarkers",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getZ()D"))
    private double exotic_worlds$playerZOnMap(double z, @Local(argsOnly = true) MapItemSavedData data,
            @Local(ordinal = 1) Player shown) {
        return exotic_worlds$seatedOnMap(data, shown.getX(), z).z;
    }

    @Unique
    private static Vec3 exotic_worlds$seatedOnMap(MapItemSavedData data, double x, double z) {
        return AtlasPointSeat.toward(data.dimension, new Vec3(data.centerX, 0.0, data.centerZ), x, z);
    }
}
