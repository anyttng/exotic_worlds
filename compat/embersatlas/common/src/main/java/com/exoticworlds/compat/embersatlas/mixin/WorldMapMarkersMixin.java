package com.exoticworlds.compat.embersatlas.mixin;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.EmbersAtlasLineInjectionTargets;
import com.exoticworlds.compat.embersatlas.WorldMapFrame;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.phys.Vec3;

import dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen;
import dev.tysontheember.embersatlas.map.MapWorld;
import dev.tysontheember.embersatlas.marker.Marker;

@Mixin(WorldMapScreen.class)
public abstract class WorldMapMarkersMixin {
    private static final String MARKER_X = "Ldev/tysontheember/embersatlas/marker/Marker;cx()D";
    private static final String MARKER_Z = "Ldev/tysontheember/embersatlas/marker/Marker;cz()D";
    private static final float LABEL_REACH_PIXELS = 48.0F;

    @Shadow
    private static double camX;

    @Shadow
    private static double camZ;

    @Shadow
    private static float zoom;

    @Unique
    private @Nullable WorldFold exotic_worlds$markerFold;

    @Unique
    private WorldCopies.@Nullable Copy exotic_worlds$markerCopy;

    @Unique
    private WorldCopies.@Nullable Copy exotic_worlds$hoveredCopy;

    @Shadow
    private MapWorld map() {
        throw new AssertionError();
    }

    @Shadow
    private float iconSize() {
        throw new AssertionError();
    }

    @Shadow
    private static float labelScale() {
        throw new AssertionError();
    }

    @WrapMethod(method = "drawMarkers")
    private @Nullable Marker exotic_worlds$drawMarkerCopies(@Coerce Object graphics, @Nullable Marker hovered,
            Operation<@Nullable Marker> original) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null) {
            return original.call(graphics, hovered);
        }

        this.exotic_worlds$markerFold = fold;
        try {
            for (WorldCopies.Copy copy : exotic_worlds$copies(fold, iconSize() + LABEL_REACH_PIXELS * labelScale())) {
                this.exotic_worlds$markerCopy = copy;
                original.call(graphics, copy.equals(this.exotic_worlds$hoveredCopy) ? hovered : null);
            }
        } finally {
            this.exotic_worlds$markerCopy = null;
        }

        return hovered;
    }

    @WrapMethod(method = "markerAt")
    private @Nullable Marker exotic_worlds$findOnCopies(double mouseX, double mouseY, Operation<@Nullable Marker> original) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null) {
            return original.call(mouseX, mouseY);
        }

        this.exotic_worlds$markerFold = fold;
        this.exotic_worlds$hoveredCopy = null;
        try {
            for (WorldCopies.Copy copy : exotic_worlds$copies(fold, iconSize())) {
                this.exotic_worlds$markerCopy = copy;
                Marker found = original.call(mouseX, mouseY);
                if (found != null) {
                    this.exotic_worlds$hoveredCopy = copy;
                    return found;
                }
            }
        } finally {
            this.exotic_worlds$markerCopy = null;
        }

        return null;
    }

    @WrapMethod(method = "drawHovered")
    private void exotic_worlds$drawHoveredOnCopy(@Coerce Object graphics, Marker marker, int mouseX, int mouseY,
            Operation<Void> original) {
        this.exotic_worlds$markerCopy = this.exotic_worlds$hoveredCopy;
        try {
            original.call(graphics, marker, mouseX, mouseY);
        } finally {
            this.exotic_worlds$markerCopy = null;
        }
    }

    @WrapOperation(method = {"drawMarkers", "markerAt", "drawHovered"},
            at = @At(value = "INVOKE", target = MARKER_X))
    private double exotic_worlds$markerOnCopyX(Marker marker, Operation<Double> original) {
        double stored = original.call(marker);
        WorldCopies.Copy copy = this.exotic_worlds$markerCopy;
        return copy == null
                ? stored
                : ClientFolds.fold(this.exotic_worlds$markerFold, stored, marker.cz()).x + copy.dx();
    }

    @WrapOperation(method = {"drawMarkers", "markerAt", "drawHovered"},
            at = @At(value = "INVOKE", target = MARKER_Z))
    private double exotic_worlds$markerOnCopyZ(Marker marker, Operation<Double> original) {
        double stored = original.call(marker);
        WorldCopies.Copy copy = this.exotic_worlds$markerCopy;
        return copy == null
                ? stored
                : ClientFolds.fold(this.exotic_worlds$markerFold, marker.cx(), stored).z + copy.dz();
    }

    @WrapOperation(method = EmbersAtlasLineInjectionTargets.RENDER, at = @At(value = "INVOKE", target = MARKER_X))
    private double exotic_worlds$spottedNearCameraX(Marker marker, Operation<Double> original) {
        return exotic_worlds$nearCamera(original.call(marker), marker.cz()).x;
    }

    @WrapOperation(method = EmbersAtlasLineInjectionTargets.RENDER, at = @At(value = "INVOKE", target = MARKER_Z))
    private double exotic_worlds$spottedNearCameraZ(Marker marker, Operation<Double> original) {
        return exotic_worlds$nearCamera(marker.cx(), original.call(marker)).z;
    }

    @Unique
    private Vec3 exotic_worlds$nearCamera(double blockX, double blockZ) {
        WorldFold fold = EmbersAtlasFold.of(map());
        Vec3 stored = new Vec3(blockX, 0.0, blockZ);
        return fold == null ? stored : fold.nearestCopy(new Vec3(camX, 0.0, camZ), stored);
    }

    @Unique
    private List<WorldCopies.Copy> exotic_worlds$copies(WorldFold fold, float reachPixels) {
        Screen screen = (Screen) (Object) this;
        return WorldMapFrame.of(camX, camZ, screen.width, screen.height, zoom).widened(reachPixels / zoom)
                .getCopies(fold, MapCopies.of(fold));
    }
}
