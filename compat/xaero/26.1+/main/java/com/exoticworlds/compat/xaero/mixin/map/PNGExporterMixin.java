package com.exoticworlds.compat.xaero.mixin.map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.exoticworlds.compat.xaero.XaeroExportAssembly;
import com.exoticworlds.compat.xaero.XaeroExportAssemblyHolder;
import com.exoticworlds.compat.xaero.XaeroInjectionTargets;

import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;

import xaero.map.MapProcessor;
import xaero.map.file.RegionDetection;
import xaero.map.file.export.PNGExporter;
import xaero.map.highlight.DimensionHighlighterHandler;
import xaero.map.region.ExportMapRegion;
import xaero.map.region.ExportMapTileChunk;
import xaero.map.region.MapLayer;
import xaero.map.region.MapRegion;
import xaero.map.world.MapDimension;

@Mixin(value = PNGExporter.class, remap = false)
public abstract class PNGExporterMixin implements XaeroExportAssemblyHolder {
    @Unique
    private final XaeroExportAssembly exotic_worlds$assembly = new XaeroExportAssembly();

    @Override
    public XaeroExportAssembly exotic_worlds$getExportAssembly() {
        return this.exotic_worlds$assembly;
    }

    @ModifyVariable(method = "export", at = @At("STORE"), name = "minRegionX")
    private int exotic_worlds$walkFromRegionX(int minRegionX, @Local(name = "minTileChunkX") int minTileChunkX,
            @Local(name = "minTileChunkZ") int minTileChunkZ, @Local(name = "maxTileChunkX") int maxTileChunkX,
            @Local(name = "maxTileChunkZ") int maxTileChunkZ) {
        this.exotic_worlds$assembly.beginFrame(minTileChunkX, minTileChunkZ, maxTileChunkX, maxTileChunkZ);
        return this.exotic_worlds$assembly.isWalking() ? 0 : minRegionX;
    }

    @ModifyVariable(method = "export", at = @At("STORE"), name = "minRegionZ")
    private int exotic_worlds$walkFromRegionZ(int minRegionZ) {
        return this.exotic_worlds$assembly.isWalking() ? 0 : minRegionZ;
    }

    @ModifyVariable(method = "export", at = @At("STORE"), name = "maxRegionX")
    private int exotic_worlds$walkToRegionX(int maxRegionX) {
        return this.exotic_worlds$assembly.isWalking() ? 0 : maxRegionX;
    }

    @ModifyVariable(method = "export", at = @At("STORE"), name = "maxRegionZ")
    private int exotic_worlds$walkToRegionZ(int maxRegionZ) {
        return this.exotic_worlds$assembly.isWalking() ? this.exotic_worlds$assembly.getLastWalkedRegion() : maxRegionZ;
    }

    @WrapOperation(
            method = "export",
            at = @At(value = "INVOKE", target = XaeroInjectionTargets.MAP_PROCESSOR_GET_LEAF_MAP_REGION))
    private MapRegion exotic_worlds$fetchSourceRegion(MapProcessor processor, int caveLayer, int regionX, int regionZ,
            boolean shouldCreate, Operation<MapRegion> original) {
        this.exotic_worlds$assembly.enterRegion(regionX, regionZ);
        return original.call(processor, caveLayer, this.exotic_worlds$assembly.getRegionX(), this.exotic_worlds$assembly.getRegionZ(),
                shouldCreate);
    }

    @WrapOperation(
            method = "export",
            at = @At(value = "INVOKE", target = "Lxaero/map/region/MapLayer;regionDetectionExists(II)Z"))
    private boolean exotic_worlds$detectSourceRegion(MapLayer layer, int regionX, int regionZ,
            Operation<Boolean> original) {
        return original.call(layer, this.exotic_worlds$assembly.getRegionX(), this.exotic_worlds$assembly.getRegionZ());
    }

    @WrapOperation(
            method = "export",
            at = @At(
                    value = "INVOKE",
                    target = "Lxaero/map/region/MapLayer;getRegionDetection(II)Lxaero/map/file/RegionDetection;"))
    private RegionDetection exotic_worlds$fetchSourceDetection(MapLayer layer, int regionX, int regionZ,
            Operation<RegionDetection> original) {
        return original.call(layer, this.exotic_worlds$assembly.getRegionX(), this.exotic_worlds$assembly.getRegionZ());
    }

    @WrapOperation(
            method = "export",
            at = @At(
                    value = "INVOKE",
                    target = "Lxaero/map/highlight/DimensionHighlighterHandler;shouldApplyRegionHighlights(IIZ)Z"))
    private boolean exotic_worlds$sourceRegionHighlights(DimensionHighlighterHandler handler, int regionX, int regionZ,
            boolean isDiscovered, Operation<Boolean> original) {
        return original.call(handler, this.exotic_worlds$assembly.getRegionX(), this.exotic_worlds$assembly.getRegionZ(), isDiscovered);
    }

    @WrapOperation(method = "export", at = @At(value = "NEW", target = "xaero/map/region/ExportMapRegion"))
    private ExportMapRegion exotic_worlds$buildSourceRegion(MapDimension dimension, int regionX, int regionZ,
            int caveLayer, Registry<Biome> biomes, Operation<ExportMapRegion> original) {
        return original.call(dimension, this.exotic_worlds$assembly.getRegionX(), this.exotic_worlds$assembly.getRegionZ(), caveLayer,
                biomes);
    }

    @WrapOperation(
            method = "export",
            at = @At(value = "INVOKE", target = "Lxaero/map/region/ExportMapTileChunk;getX()I"))
    private int exotic_worlds$slotX(ExportMapTileChunk chunk, Operation<Integer> original) {
        return this.exotic_worlds$assembly.isWalking() ? this.exotic_worlds$assembly.tileChunkX(chunk) : original.call(chunk);
    }

    @WrapOperation(
            method = "export",
            at = @At(value = "INVOKE", target = "Lxaero/map/region/ExportMapTileChunk;getZ()I"))
    private int exotic_worlds$slotZ(ExportMapTileChunk chunk, Operation<Integer> original) {
        return this.exotic_worlds$assembly.isWalking() ? this.exotic_worlds$assembly.tileChunkZ(chunk) : original.call(chunk);
    }
}
