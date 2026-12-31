package com.exoticworlds.compat.mapstitch.mixin;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.map.AtlasSeamLines;
import com.exoticworlds.compat.map.AtlasTileMemo;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.compat.mapstitch.WorldMapView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Window;
import com.uber.nullaway.annotations.Initializer;

import me.pajic.mapstitch.pin.Pin;
import me.pajic.mapstitch.platform.MultiVersionUtil;
import me.pajic.mapstitch.util.PlayerMarkers;
import me.pajic.mapstitch.worldmap.WorldMapScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

@Mixin(WorldMapScreen.class)
public abstract class WorldMapScreenMixin {
    private static final String SCREEN_TO_WORLD_X = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;screenToWorldX(D)D";

    private static final String SCREEN_TO_WORLD_Z = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;screenToWorldZ(D)D";

    @Shadow
    @Final
    private static Map<WorldMapScreen.GridPos, Object> MAPS;

    @Shadow
    private static ResourceLocation dimensionId;

    @Shadow
    private static int posX;

    @Shadow
    private static int posZ;

    @Shadow
    private static int zoomLevel;

    @Shadow
    private int mapSize;

    @Shadow
    private double mapPixels;

    @Shadow
    private double camX;

    @Shadow
    private double camZ;

    @Shadow
    private int mouseX;

    @Shadow
    private int mouseY;

    @Shadow
    private float zoom;

    @Shadow
    private double renderZoomLevel;

    @Shadow
    private int screenW;

    @Shadow
    private int screenH;

    @Shadow
    private int scale;

    @Shadow
    private int previewX;

    @Shadow
    private int previewZ;

    @Shadow
    private boolean mapSourcesPresent;

    @Shadow
    private boolean grid;

    @Shadow
    private boolean gridAllowed;

    @Unique
    private WorldMapView exotic_worlds$view;

    @Unique
    private List<WorldCopies.Copy> exotic_worlds$copies;

    @Unique
    private WorldCopies.Copy exotic_worlds$copy;

    @Unique
    private AtlasTileMemo exotic_worlds$tileMemo;

    @Shadow
    public abstract WorldMapScreen.GridPos screenToGrid(double screenX, double screenY, int scale);

    @Shadow
    public abstract int gridOriginX(int gx);

    @Shadow
    public abstract int gridOriginZ(int gy);

    @Shadow
    private int originX(int gx, int scale) {
        throw new AssertionError();
    }

    @Shadow
    private int originZ(int gy, int scale) {
        throw new AssertionError();
    }

    @Shadow
    public abstract double worldToScreenX(double worldX);

    @Shadow
    public abstract double worldToScreenZ(double worldZ);

    @Shadow
    public abstract double screenToWorldX(double screenX);

    @Shadow
    public abstract double screenToWorldZ(double screenY);

    @Initializer
    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$openOnTheWorld(CallbackInfo ci) {
        this.exotic_worlds$view = exotic_worlds$viewOfDimension();
        this.exotic_worlds$copies = List.of(WorldCopies.IDENTITY);
        this.exotic_worlds$copy = WorldCopies.IDENTITY;
        this.exotic_worlds$tileMemo = new AtlasTileMemo();
        exotic_worlds$setCamera(this.exotic_worlds$view.opened(exotic_worlds$getCamera()));
    }

    @Inject(method = "updateZoom", at = @At("HEAD"))
    private void exotic_worlds$raiseZoom(CallbackInfo ci) {
        this.exotic_worlds$view = exotic_worlds$viewOfDimension();
        Window window = Minecraft.getInstance().getWindow();
        int floor = this.exotic_worlds$view.zoomLevelFloor(this.scale, window.getGuiScaledWidth(),
                window.getGuiScaledHeight());
        zoomLevel = Math.max(zoomLevel, floor);
        this.renderZoomLevel = Math.max(this.renderZoomLevel, floor);
    }

    @Inject(method = "updateZoom", at = @At("RETURN"))
    private void exotic_worlds$holdView(CallbackInfo ci) {
        exotic_worlds$holdCamera();
    }

    @WrapMethod(method = "centerMap")
    private void exotic_worlds$centerOnNearestCopy(Operation<Void> original) {
        Vec3 before = exotic_worlds$getCamera();
        original.call();
        exotic_worlds$setCamera(this.exotic_worlds$view.centered(before, exotic_worlds$getCamera()));
        exotic_worlds$holdCamera();
    }

    @ModifyExpressionValue(
            method = "renderMaps",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos exotic_worlds$foldedPlayer(BlockPos pos) {
        return ClientFolds.fold(ClientFolds.getCurrent(), pos);
    }

    @WrapMethod(method = "renderMaps")
    private void exotic_worlds$drawMapCopies(GuiGraphics graphics, int minGridX, int maxGridX, int minGridZ,
            int maxGridZ, Operation<Void> original) {
        Vec3 before = exotic_worlds$getCamera();
        original.call(graphics, minGridX, maxGridX, minGridZ, maxGridZ);
        Vec3 camera = exotic_worlds$getCamera();
        this.exotic_worlds$copies = this.exotic_worlds$view.copies(camera, this.screenW / 2.0 / this.zoom,
                this.screenH / 2.0 / this.zoom, this.mapSize);
        if (!this.mapSourcesPresent) {
            return;
        }

        boolean isGridStale = this.exotic_worlds$view.isSingle() && !camera.equals(before);
        for (WorldCopies.Copy copy : this.exotic_worlds$copies) {
            if (!copy.isIdentity() || isGridStale) {
                exotic_worlds$lookFromCopy(camera, copy);
                exotic_worlds$drawHeldMaps(graphics);
            }
        }

        exotic_worlds$lookFromCopy(camera, WorldCopies.IDENTITY);
    }

    @WrapOperation(
            method = "renderMaps",
            at = @At(value = "INVOKE",
                    target = "Lme/pajic/mapstitch/platform/MultiVersionUtil;renderMap(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/level/saveddata/maps/MapId;Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;Lme/pajic/mapstitch/worldmap/WorldMapScreen$GridPos;Z)V"))
    private void exotic_worlds$drawTileInsideTheWorld(MultiVersionUtil util, Minecraft minecraft, GuiGraphics graphics,
            MapId id, MapItemSavedData data, WorldMapScreen.GridPos cell, boolean isMinimap, Operation<Void> original) {
        boolean isClipped = exotic_worlds$clipTile(graphics, cell);
        original.call(util, minecraft, graphics, id, data, cell, isMinimap);
        exotic_worlds$finishTile(graphics, cell, isClipped);
    }

    @WrapMethod(method = "renderDecorations")
    private void exotic_worlds$drawDecorationCopies(GuiGraphics graphics, Operation<Void> original) {
        Vec3 camera = exotic_worlds$getCamera();
        boolean isClipped = this.exotic_worlds$view.isSingle();
        if (isClipped) {
            exotic_worlds$clipWorld(graphics);
        }

        for (WorldCopies.Copy copy : this.exotic_worlds$copies) {
            exotic_worlds$lookFromCopy(camera, copy);
            original.call(graphics);
        }

        exotic_worlds$lookFromCopy(camera, WorldCopies.IDENTITY);
        if (isClipped) {
            exotic_worlds$unclip(graphics);
        }
    }

    @WrapOperation(
            method = "renderExplorationMarkers",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"))
    private void exotic_worlds$seatExplorationMarkers(Map<WorldMapScreen.GridPos, Object> markers,
            BiConsumer<WorldMapScreen.GridPos, Object> draw, Operation<Void> original) {
        BiConsumer<WorldMapScreen.GridPos, Object> seated = (cell, held) -> {
            Vec3 camera = exotic_worlds$getCamera();
            Vec3 marker = exotic_worlds$markerPoint(cell, (ExplorationMarkersAccessor) held);
            Vec3 seat = this.exotic_worlds$view.seat(camera, marker.x, marker.z);
            exotic_worlds$setCamera(camera.add(marker.x - seat.x, 0.0, marker.z - seat.z));
            draw.accept(cell, held);
            exotic_worlds$setCamera(camera);
        };
        original.call(markers, seated);
    }

    @WrapOperation(
            method = "renderPlayerMarkers",
            at = @At(value = "INVOKE",
                    target = "Lme/pajic/mapstitch/util/PlayerMarkers;lerpX(Lnet/minecraft/world/entity/player/Player;F)D"))
    private double exotic_worlds$playerX(Player player, float partialTick, Operation<Double> original) {
        return exotic_worlds$seat(original.call(player, partialTick), PlayerMarkers.lerpZ(player, partialTick)).x;
    }

    @WrapOperation(
            method = "renderPlayerMarkers",
            at = @At(value = "INVOKE",
                    target = "Lme/pajic/mapstitch/util/PlayerMarkers;lerpZ(Lnet/minecraft/world/entity/player/Player;F)D"))
    private double exotic_worlds$playerZ(Player player, float partialTick, Operation<Double> original) {
        return exotic_worlds$seat(PlayerMarkers.lerpX(player, partialTick), original.call(player, partialTick)).z;
    }

    @ModifyExpressionValue(
            method = "renderPlayerMarkers",
            at = @At(value = "FIELD", target = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;posX:I",
                    opcode = Opcodes.GETSTATIC))
    private int exotic_worlds$ownX(int x) {
        return Mth.floor(exotic_worlds$seat(x, posZ).x);
    }

    @ModifyExpressionValue(
            method = "renderPlayerMarkers",
            at = @At(value = "FIELD", target = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;posZ:I",
                    opcode = Opcodes.GETSTATIC))
    private int exotic_worlds$ownZ(int z) {
        return Mth.floor(exotic_worlds$seat(posX, z).z);
    }

    @WrapOperation(method = "pinScreenX",
            at = @At(value = "INVOKE", target = "Lme/pajic/mapstitch/pin/Pin;x()I"))
    private int exotic_worlds$pinX(Pin pin, Operation<Integer> original) {
        return Mth.floor(exotic_worlds$seat(original.call(pin), pin.z()).x);
    }

    @WrapOperation(method = "pinScreenY",
            at = @At(value = "INVOKE", target = "Lme/pajic/mapstitch/pin/Pin;z()I"))
    private int exotic_worlds$pinZ(Pin pin, Operation<Integer> original) {
        return Mth.floor(exotic_worlds$seat(pin.x(), original.call(pin)).z);
    }

    @ModifyExpressionValue(
            method = "renderPins",
            at = @At(value = "FIELD", target = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;previewX:I",
                    opcode = Opcodes.GETFIELD))
    private int exotic_worlds$previewX(int x) {
        return Mth.floor(exotic_worlds$seat(x, this.previewZ).x);
    }

    @ModifyExpressionValue(
            method = "renderPins",
            at = @At(value = "FIELD", target = "Lme/pajic/mapstitch/worldmap/WorldMapScreen;previewZ:I",
                    opcode = Opcodes.GETFIELD))
    private int exotic_worlds$previewZ(int z) {
        return Mth.floor(exotic_worlds$seat(this.previewX, z).z);
    }

    @ModifyExpressionValue(method = "openPinPlacement",
            at = @At(value = "INVOKE", target = SCREEN_TO_WORLD_X))
    private double exotic_worlds$placedX(double worldX, @Local(argsOnly = true, ordinal = 1) double screenY) {
        return this.exotic_worlds$view.canonical(worldX, screenToWorldZ(screenY)).x;
    }

    @ModifyExpressionValue(method = "openPinPlacement",
            at = @At(value = "INVOKE", target = SCREEN_TO_WORLD_Z))
    private double exotic_worlds$placedZ(double worldZ, @Local(argsOnly = true, ordinal = 0) double screenX) {
        return this.exotic_worlds$view.canonical(screenToWorldX(screenX), worldZ).z;
    }

    @ModifyExpressionValue(method = "renderPosAtCursor",
            at = @At(value = "INVOKE", target = SCREEN_TO_WORLD_X))
    private double exotic_worlds$cursorX(double worldX, @Local(argsOnly = true, ordinal = 1) int cursorY) {
        return this.exotic_worlds$view.canonical(worldX, screenToWorldZ(cursorY)).x;
    }

    @ModifyExpressionValue(method = "renderPosAtCursor",
            at = @At(value = "INVOKE", target = SCREEN_TO_WORLD_Z))
    private double exotic_worlds$cursorZ(double worldZ, @Local(argsOnly = true, ordinal = 0) int cursorX) {
        return this.exotic_worlds$view.canonical(screenToWorldX(cursorX), worldZ).z;
    }

    @ModifyArg(method = "renderGrid",
            at = @At(value = "INVOKE", target = "Ljava/lang/Integer;toString(I)Ljava/lang/String;", ordinal = 0))
    private int exotic_worlds$labelX(int worldX) {
        return Mth.floor(this.exotic_worlds$view.labelPoint(worldX, this.camZ).x);
    }

    @ModifyArg(method = "renderGrid",
            at = @At(value = "INVOKE", target = "Ljava/lang/Integer;toString(I)Ljava/lang/String;", ordinal = 1))
    private int exotic_worlds$labelZ(int worldZ) {
        return Mth.floor(this.exotic_worlds$view.labelPoint(this.camX, worldZ).z);
    }

    @WrapOperation(
            method = "ejectMapAtCursor",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;remove(Ljava/lang/Object;)Ljava/lang/Object;"))
    private @Nullable Object exotic_worlds$ejectCopyUnderCursor(Map<WorldMapScreen.GridPos, ?> held, Object cell,
            Operation<Object> original) {
        return original.call(held, exotic_worlds$heldCellUnderCursor(held, (WorldMapScreen.GridPos) cell));
    }

    @Unique
    private WorldMapScreen.GridPos exotic_worlds$heldCellUnderCursor(Map<WorldMapScreen.GridPos, ?> held,
            WorldMapScreen.GridPos cell) {
        if (held.containsKey(cell)) {
            return cell;
        }

        Vec3 camera = exotic_worlds$getCamera();
        WorldMapScreen.GridPos found = cell;
        for (WorldCopies.Copy copy : this.exotic_worlds$copies) {
            exotic_worlds$lookFromCopy(camera, copy);
            WorldMapScreen.GridPos onCopy = screenToGrid(this.mouseX, this.mouseY, cell.scale());
            if (held.containsKey(onCopy)) {
                found = onCopy;
                break;
            }
        }

        exotic_worlds$lookFromCopy(camera, WorldCopies.IDENTITY);
        return found;
    }

    @Unique
    private void exotic_worlds$drawHeldMaps(GuiGraphics graphics) {
        MultiVersionUtil util = MultiVersionUtil.INSTANCE;
        float pixelScale = (float) (this.mapPixels / WorldMapView.MAP_PIXELS);
        for (Map.Entry<WorldMapScreen.GridPos, Object> entry : MAPS.entrySet()) {
            WorldMapScreen.GridPos cell = entry.getKey();
            double left = worldToScreenX(gridOriginX(cell.gx()));
            double top = worldToScreenZ(gridOriginZ(cell.gy()));
            if (cell.scale() != this.scale || left >= this.screenW || top >= this.screenH
                    || left + this.mapPixels <= 0.0 || top + this.mapPixels <= 0.0) {
                continue;
            }

            HeldMapAccessor held = (HeldMapAccessor) entry.getValue();
            util.pushPose(graphics);
            util.translatePose(graphics, (float) left, (float) top, 0.0F);
            util.scalePose(graphics, pixelScale, pixelScale, 0.0F);
            boolean isClipped = exotic_worlds$clipTile(graphics, cell);
            util.renderMap(Minecraft.getInstance(), graphics, held.exotic_worlds$getId(), held.exotic_worlds$getData(),
                    cell, false);
            exotic_worlds$finishTile(graphics, cell, isClipped);
            util.popPose(graphics);
        }
    }

    @Unique
    private boolean exotic_worlds$clipTile(GuiGraphics graphics, WorldMapScreen.GridPos cell) {
        if (!this.exotic_worlds$view.isSingle()) {
            return false;
        }

        int left = gridOriginX(cell.gx());
        int top = gridOriginZ(cell.gy());
        WorldMapView.Span x = this.exotic_worlds$view.tilePixels(Direction.Axis.X,
                left + this.exotic_worlds$copy.dx(), this.mapSize);
        WorldMapView.Span z = this.exotic_worlds$view.tilePixels(Direction.Axis.Z,
                top + this.exotic_worlds$copy.dz(), this.mapSize);
        int blocksPerPixel = this.mapSize / WorldMapView.MAP_PIXELS;
        graphics.flush();
        graphics.enableScissor(Mth.floor(worldToScreenX(left + x.min() * blocksPerPixel)),
                Mth.floor(worldToScreenZ(top + z.min() * blocksPerPixel)),
                Mth.ceil(worldToScreenX(left + x.max() * blocksPerPixel)),
                Mth.ceil(worldToScreenZ(top + z.max() * blocksPerPixel)));
        return true;
    }

    @Unique
    private void exotic_worlds$finishTile(GuiGraphics graphics, WorldMapScreen.GridPos cell, boolean isClipped) {
        if (isClipped) {
            exotic_worlds$unclip(graphics);
        }

        if (this.gridAllowed && this.grid && this.exotic_worlds$view.mode().isDrawingSeamLines()) {
            int half = this.mapSize / 2;
            AtlasSeamLines.draw(graphics, this.exotic_worlds$tileMemo.seamLines(this.exotic_worlds$view.fold(),
                    gridOriginX(cell.gx()) + half, gridOriginZ(cell.gy()) + half, this.mapSize));
        }
    }

    @Unique
    private void exotic_worlds$clipWorld(GuiGraphics graphics) {
        WorldMapView.Span x = this.exotic_worlds$view.blocks(Direction.Axis.X, screenToWorldX(0.0),
                screenToWorldX(this.screenW));
        WorldMapView.Span z = this.exotic_worlds$view.blocks(Direction.Axis.Z, screenToWorldZ(0.0),
                screenToWorldZ(this.screenH));
        graphics.flush();
        graphics.enableScissor(Mth.floor(worldToScreenX(x.min())), Mth.floor(worldToScreenZ(z.min())),
                Mth.ceil(worldToScreenX(x.max())), Mth.ceil(worldToScreenZ(z.max())));
    }

    @Unique
    private static void exotic_worlds$unclip(GuiGraphics graphics) {
        graphics.flush();
        graphics.disableScissor();
    }

    @Unique
    private Vec3 exotic_worlds$markerPoint(WorldMapScreen.GridPos cell, ExplorationMarkersAccessor held) {
        int left = this.originX(cell.gx(), cell.scale());
        int top = this.originZ(cell.gy(), cell.scale());
        int blocksPerPixel = 1 << cell.scale();
        List<MapDecoration> markers = held.exotic_worlds$getMarkers();
        double pixelX = markers.isEmpty() ? 0.0 : markers.getFirst().x() / 2.0;
        double pixelZ = markers.isEmpty() ? 0.0 : markers.getFirst().y() / 2.0;
        return new Vec3(left + (pixelX + WorldMapView.MAP_PIXELS / 2.0) * blocksPerPixel, 0.0,
                top + (pixelZ + WorldMapView.MAP_PIXELS / 2.0) * blocksPerPixel);
    }

    @Unique
    private Vec3 exotic_worlds$seat(double x, double z) {
        return this.exotic_worlds$view.seat(exotic_worlds$getCamera(), x, z);
    }

    @Unique
    private void exotic_worlds$holdCamera() {
        Window window = Minecraft.getInstance().getWindow();
        exotic_worlds$setCamera(this.exotic_worlds$view.held(exotic_worlds$getCamera(),
                window.getGuiScaledWidth() / 2.0 / this.zoom, window.getGuiScaledHeight() / 2.0 / this.zoom));
    }

    @Unique
    private void exotic_worlds$lookFromCopy(Vec3 camera, WorldCopies.Copy copy) {
        this.exotic_worlds$copy = copy;
        exotic_worlds$setCamera(camera.add(-copy.dx(), 0.0, -copy.dz()));
    }

    @Unique
    private Vec3 exotic_worlds$getCamera() {
        return new Vec3(this.camX, 0.0, this.camZ);
    }

    @Unique
    private void exotic_worlds$setCamera(Vec3 camera) {
        this.camX = camera.x;
        this.camZ = camera.z;
    }

    @Unique
    private static WorldMapView exotic_worlds$viewOfDimension() {
        return WorldMapView.of(ClientFolds.of(ResourceKey.create(Registries.DIMENSION, dimensionId)));
    }
}
