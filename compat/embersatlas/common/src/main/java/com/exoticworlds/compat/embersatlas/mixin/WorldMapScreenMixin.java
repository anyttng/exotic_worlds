package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.WorldMapFrame;
import com.exoticworlds.compat.embersatlas.WorldMapSeat;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.FullscreenZoomFloor;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(WorldMapScreen.class)
public abstract class WorldMapScreenMixin {
    private static final String TO_WORLD_X =
            "Ldev/tysontheember/embersatlas/client/worldmap/WorldMapScreen;toWorldX(D)D";
    private static final String TO_WORLD_Z =
            "Ldev/tysontheember/embersatlas/client/worldmap/WorldMapScreen;toWorldZ(D)D";
    private static final int CHUNK_BLOCKS = EmbersAtlasFold.CHUNK_BLOCKS;

    @Unique
    private static final WorldMapSeat exotic_worlds$seat = new WorldMapSeat();

    @Shadow
    private static double camX;

    @Shadow
    private static double camZ;

    @Shadow
    private static float zoom;

    @Shadow
    private static boolean follow;

    @Shadow
    private double anchorWorldX;

    @Shadow
    private double anchorWorldZ;

    @Shadow
    private double dragCamX;

    @Shadow
    private double dragCamZ;

    @Shadow
    private int selX0;

    @Shadow
    private int selZ0;

    @Shadow
    private int selX1;

    @Shadow
    private int selZ1;

    @Shadow
    private MapWorld map() {
        throw new AssertionError();
    }

    @Shadow
    private boolean viewingCurrent() {
        throw new AssertionError();
    }

    @Shadow
    private float minZoom() {
        throw new AssertionError();
    }

    @Shadow
    private double toWorldX(double screenX) {
        throw new AssertionError();
    }

    @Shadow
    private double toWorldZ(double screenY) {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "minZoom", at = @At("RETURN"))
    private float exotic_worlds$raiseZoomFloor(float original) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null) {
            return original;
        }

        Screen screen = (Screen) (Object) this;
        return Math.max(original, MapCopies.of(fold) == MapCopies.SINGLE
                ? FullscreenZoomFloor.embersAtlasCoverZoom(fold, screen.width, screen.height)
                : FullscreenZoomFloor.embersAtlasZoom(fold));
    }

    @Inject(method = "slide", at = @At("RETURN"))
    private void exotic_worlds$holdCamera(CallbackInfo ci) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null) {
            return;
        }

        Screen screen = (Screen) (Object) this;
        WorldMapSeat.Seated seated = exotic_worlds$seat.hold(fold, MapCopies.of(fold), exotic_worlds$viewedPlayer(),
                follow && viewingCurrent(), WorldMapFrame.of(camX, camZ, screen.width, screen.height,
                        Math.max(zoom, minZoom())));
        this.dragCamX = this.dragCamX + seated.x() - camX;
        this.dragCamZ = this.dragCamZ + seated.z() - camZ;
        camX = seated.x();
        camZ = seated.z();
        this.anchorWorldX = this.anchorWorldX + seated.lapX();
        this.anchorWorldZ = this.anchorWorldZ + seated.lapZ();
        this.selX0 = this.selX0 + seated.lapX() / CHUNK_BLOCKS;
        this.selX1 = this.selX1 + seated.lapX() / CHUNK_BLOCKS;
        this.selZ0 = this.selZ0 + seated.lapZ() / CHUNK_BLOCKS;
        this.selZ1 = this.selZ1 + seated.lapZ() / CHUNK_BLOCKS;
    }

    @WrapMethod(method = "goTo")
    private void exotic_worlds$goToShownCopy(double blockX, double blockZ, Operation<Void> original) {
        WorldFold fold = EmbersAtlasFold.of(map());
        if (fold == null) {
            original.call(blockX, blockZ);
            return;
        }

        Vec3 seated = WorldMapSeat.seat(fold, MapCopies.of(fold), exotic_worlds$viewedPlayer(),
                new Vec3(blockX, 0.0, blockZ));
        original.call(seated.x, seated.z);
    }

    @WrapOperation(method = {"mapEntries", "claimHover", "claimEntries"},
            at = @At(value = "INVOKE", target = TO_WORLD_X))
    private double exotic_worlds$foldPointX(WorldMapScreen screen, double mouseX, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 1) double mouseY) {
        return exotic_worlds$insideWorld(original.call(screen, mouseX), toWorldZ(mouseY)).x;
    }

    @WrapOperation(method = {"mapEntries", "claimHover", "claimEntries"},
            at = @At(value = "INVOKE", target = TO_WORLD_Z))
    private double exotic_worlds$foldPointZ(WorldMapScreen screen, double mouseY, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 0) double mouseX) {
        return exotic_worlds$insideWorld(toWorldX(mouseX), original.call(screen, mouseY)).z;
    }

    @WrapOperation(method = "drawHud", at = @At(value = "INVOKE", target = TO_WORLD_X))
    private double exotic_worlds$foldReadoutX(WorldMapScreen screen, double mouseX, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 1) int mouseY) {
        return exotic_worlds$insideWorld(original.call(screen, mouseX), toWorldZ(mouseY)).x;
    }

    @WrapOperation(method = "drawHud", at = @At(value = "INVOKE", target = TO_WORLD_Z))
    private double exotic_worlds$foldReadoutZ(WorldMapScreen screen, double mouseY, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 0) int mouseX) {
        return exotic_worlds$insideWorld(toWorldX(mouseX), original.call(screen, mouseY)).z;
    }

    @Unique
    private Vec3 exotic_worlds$insideWorld(double blockX, double blockZ) {
        return ClientFolds.fold(EmbersAtlasFold.of(map()), blockX, blockZ);
    }

    @Unique
    private @Nullable Vec3 exotic_worlds$viewedPlayer() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && viewingCurrent() ? player.position() : null;
    }
}
