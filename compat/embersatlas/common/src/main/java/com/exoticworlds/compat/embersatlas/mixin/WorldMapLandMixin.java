package com.exoticworlds.compat.embersatlas.mixin;

import java.util.List;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.DrawnLand;
import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.EmbersAtlasLineInjectionTargets;
import com.exoticworlds.compat.embersatlas.LandPass;
import com.exoticworlds.compat.embersatlas.LandQuad;
import com.exoticworlds.compat.embersatlas.WorldMapFrame;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.BufferBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(WorldMapScreen.class)
public abstract class WorldMapLandMixin {
    private static final String SET_UV =
            "Lcom/mojang/blaze3d/vertex/VertexConsumer;setUv(FF)Lcom/mojang/blaze3d/vertex/VertexConsumer;";
    private static final String QUAD = "quad";
    private static final int MAX_BUDGET_SHARE = 16;

    @Unique
    private static @Nullable DrawnLand exotic_worlds$land;

    @Shadow
    private static double camX;

    @Shadow
    private static double camZ;

    @Shadow
    private static float zoom;

    @Shadow
    private int stackShare;

    @WrapMethod(method = "drawTerrain")
    private void exotic_worlds$drawWorldCopies(@Coerce Object graphics, MapWorld map, boolean isLive,
            boolean isShimmering, float brightness, float alpha, Operation<Void> original) {
        WorldFold fold = EmbersAtlasFold.of(map);
        if (fold == null) {
            original.call(graphics, map, isLive, isShimmering, brightness, alpha);
            return;
        }

        Screen screen = (Screen) (Object) this;
        WorldMapFrame view = WorldMapFrame.of(camX, camZ, screen.width, screen.height, zoom);
        List<LandPass> passes = LandPass.of(view.getPieces(fold, MapCopies.of(fold)));
        if (isLive) {
            DrawnLand.remember(passes);
        }

        boolean isMinified = zoom * Minecraft.getInstance().getWindow().getGuiScale() < 1.0;
        int share = this.stackShare;
        this.stackShare = Math.min(share * passes.size(), MAX_BUDGET_SHARE);
        try {
            for (int i = 0; i < passes.size(); i++) {
                LandPass pass = passes.get(i);
                exotic_worlds$land = new DrawnLand(pass, view, isMinified, i == passes.size() - 1);
                camX = pass.getCenterX();
                camZ = pass.getCenterZ();
                original.call(graphics, map, isLive, isShimmering, brightness, alpha);
            }
        } finally {
            exotic_worlds$land = null;
            camX = view.centerX();
            camZ = view.centerZ();
            this.stackShare = share;
        }
    }

    @ModifyVariable(method = "drawTerrain", at = @At("STORE"), ordinal = 0)
    private double exotic_worlds$spanPassWidth(double halfWidth) {
        DrawnLand land = exotic_worlds$land;
        return land == null ? halfWidth : land.pass().getHalfWidth();
    }

    @ModifyVariable(method = "drawTerrain", at = @At("STORE"), ordinal = 1)
    private double exotic_worlds$spanPassHeight(double halfHeight) {
        DrawnLand land = exotic_worlds$land;
        return land == null ? halfHeight : land.pass().getHalfHeight();
    }

    @WrapOperation(method = "drawTerrain", at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/SharedMap;"
                    + "view(Ldev/tysontheember/embersatlas/map/MapWorld;IIIIDD)V"))
    private void exotic_worlds$shareWholeView(MapWorld map, int minRegionX, int minRegionZ, int maxRegionX,
            int maxRegionZ, double centerX, double centerZ, Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        if (land == null) {
            original.call(map, minRegionX, minRegionZ, maxRegionX, maxRegionZ, centerX, centerZ);
            return;
        }

        WorldMapFrame view = land.view();
        original.call(map, EmbersAtlasFold.regionOfBlock(view.getMinX()),
                EmbersAtlasFold.regionOfBlock(view.getMinZ()), EmbersAtlasFold.regionOfBlock(view.getMaxX() - 1),
                EmbersAtlasFold.regionOfBlock(view.getMaxZ() - 1), view.centerX(), view.centerZ());
    }

    @WrapOperation(method = "drawTerrain", at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/lod/LodLand;"
                    + "view(Ldev/tysontheember/embersatlas/map/MapWorld;DD)V"))
    private void exotic_worlds$readAroundCamera(MapWorld map, double centerX, double centerZ,
            Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        original.call(map, land == null ? centerX : land.view().centerX(),
                land == null ? centerZ : land.view().centerZ());
    }

    @WrapOperation(method = "drawTerrain", at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/map/MapWorld;rasterView(DDJ)V"))
    private void exotic_worlds$rasterFromCamera(MapWorld map, double centerX, double centerZ, long budgetNanos,
            Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        LandPass.Focus focus = land == null
                ? new LandPass.Focus(centerX, centerZ)
                : land.pass().focusNear(land.view().centerX(), land.view().centerZ());
        original.call(map, focus.x(), focus.z(), budgetNanos);
    }

    @ModifyExpressionValue(method = "drawTerrain", at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/DayTint;"
                    + "lights(Ldev/tysontheember/embersatlas/map/MapWorld;F)Z"))
    private boolean exotic_worlds$startLights(boolean isLit) {
        DrawnLand land = exotic_worlds$land;
        if (land != null && isLit) {
            land.startBlending();
        }

        return isLit;
    }

    @ModifyExpressionValue(method = {"drawTerrain", "drawLod"}, at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/ShipLayer;"
                    + "shown(Ldev/tysontheember/embersatlas/map/MapWorld;)Z"))
    private boolean exotic_worlds$drawShipsOnce(boolean isShown) {
        DrawnLand land = exotic_worlds$land;
        return isShown && (land == null || land.isLast());
    }

    @WrapOperation(method = {"drawTerrain", "drawLod"}, at = @At(value = "INVOKE",
            target = "Ldev/tysontheember/embersatlas/client/ShipLayer;"
                    + "draw(Lorg/joml/Matrix4f;DDLdev/tysontheember/embersatlas/map/MapWorld;)V"))
    private void exotic_worlds$drawShipsNearPlayer(Matrix4f matrix, double centerX, double centerZ, MapWorld map,
            Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        original.call(matrix, land == null ? centerX : land.view().centerX(),
                land == null ? centerZ : land.view().centerZ(), map);
    }

    @Inject(method = "drawQuad", at = @At("HEAD"))
    private static void exotic_worlds$clipQuad(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) float left,
            @Local(argsOnly = true, ordinal = 1) float top,
            @Local(argsOnly = true, ordinal = EmbersAtlasLineInjectionTargets.QUAD_SIZE_ORDINAL) int size,
            @Local(argsOnly = true, ordinal = 2) float textureLeft,
            @Local(argsOnly = true, ordinal = 3) float textureTop,
            @Local(argsOnly = true, ordinal = 4) float textureSize, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        DrawnLand land = exotic_worlds$land;
        quad.set(land == null ? null : land.quad(left, top, size, textureLeft, textureTop, textureSize));
    }

    @ModifyArg(method = "drawQuad", index = 1,
            at = @At(value = "INVOKE", target = EmbersAtlasLineInjectionTargets.ADD_VERTEX))
    private static float exotic_worlds$clipCornerX(float corner, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        LandQuad clipped = quad.get();
        return clipped == null ? corner : clipped.cornerX(corner);
    }

    @ModifyArg(method = "drawQuad", index = 2,
            at = @At(value = "INVOKE", target = EmbersAtlasLineInjectionTargets.ADD_VERTEX))
    private static float exotic_worlds$clipCornerZ(float corner, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        LandQuad clipped = quad.get();
        return clipped == null ? corner : clipped.cornerZ(corner);
    }

    @ModifyArg(method = "drawQuad", index = 0, at = @At(value = "INVOKE", target = SET_UV))
    private static float exotic_worlds$clipTextureU(float corner, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        LandQuad clipped = quad.get();
        return clipped == null ? corner : clipped.textureU(corner);
    }

    @ModifyArg(method = "drawQuad", index = 1, at = @At(value = "INVOKE", target = SET_UV))
    private static float exotic_worlds$clipTextureV(float corner, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        LandQuad clipped = quad.get();
        return clipped == null ? corner : clipped.textureV(corner);
    }

    @Inject(method = "drawQuad", at = @At(value = "INVOKE", target = EmbersAtlasLineInjectionTargets.END_QUAD))
    private static void exotic_worlds$addOtherCopies(CallbackInfo ci, @Local(argsOnly = true) Matrix4f matrix,
            @Local BufferBuilder buffer, @Share(QUAD) LocalRef<@Nullable LandQuad> quad) {
        LandQuad clipped = quad.get();
        if (clipped != null) {
            clipped.addOtherCopies(buffer, matrix);
        }
    }

    @WrapMethod(method = "shimmerCell")
    private void exotic_worlds$shimmerCopies(Matrix4f matrix, int blockX, int blockZ, int cell, int shift,
            Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        if (land == null) {
            original.call(matrix, blockX, blockZ, cell, shift);
            return;
        }

        try {
            for (WorldCopies.Copy copy : land.pass().getCopies()) {
                if (land.isShowing(copy, blockX, blockZ, cell)) {
                    exotic_worlds$lookAtCopy(land, copy);
                    original.call(matrix, blockX, blockZ, cell, shift);
                }
            }
        } finally {
            exotic_worlds$lookAtPass(land);
        }
    }

    @WrapMethod(method = "lodPending")
    private void exotic_worlds$shimmerUnreadCopies(Matrix4f matrix, double halfWidth, double halfHeight,
            Operation<Void> original) {
        DrawnLand land = exotic_worlds$land;
        if (land == null) {
            original.call(matrix, halfWidth, halfHeight);
            return;
        }

        try {
            for (WorldCopies.Copy copy : land.pass().getCopies()) {
                exotic_worlds$lookAtCopy(land, copy);
                original.call(matrix, land.view().halfWidth(), land.view().halfHeight());
            }
        } finally {
            exotic_worlds$lookAtPass(land);
        }
    }

    @ModifyArg(method = {"shimmerCell", "lodPending"}, index = 1,
            at = @At(value = "INVOKE", target = EmbersAtlasLineInjectionTargets.ADD_VERTEX))
    private float exotic_worlds$clipShimmerX(float corner) {
        DrawnLand land = exotic_worlds$land;
        return land == null ? corner : land.clampX(corner, camX);
    }

    @ModifyArg(method = {"shimmerCell", "lodPending"}, index = 2,
            at = @At(value = "INVOKE", target = EmbersAtlasLineInjectionTargets.ADD_VERTEX))
    private float exotic_worlds$clipShimmerZ(float corner) {
        DrawnLand land = exotic_worlds$land;
        return land == null ? corner : land.clampZ(corner, camZ);
    }

    @Unique
    private static void exotic_worlds$lookAtCopy(DrawnLand land, WorldCopies.Copy copy) {
        camX = land.view().centerX() - copy.dx();
        camZ = land.view().centerZ() - copy.dz();
    }

    @Unique
    private static void exotic_worlds$lookAtPass(DrawnLand land) {
        camX = land.pass().getCenterX();
        camZ = land.pass().getCenterZ();
    }
}
