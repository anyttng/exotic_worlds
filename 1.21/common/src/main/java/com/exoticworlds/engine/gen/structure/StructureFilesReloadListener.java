package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.exoticworlds.ExoticWorlds;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class StructureFilesReloadListener extends SimpleJsonResourceReloadListener {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, StructureFile.NAME);

    private static final Gson GSON = new Gson();

    public StructureFilesReloadListener() {
        super(GSON, StructureFile.DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<ShippedStructureFile> shipped = new ArrayList<>();
        files.forEach((id, json) -> ShippedStructureFile.modOf(id.getPath())
                .ifPresent(mod -> StructureFile.CODEC.parse(JsonOps.INSTANCE, json)
                        .ifSuccess(file -> shipped.add(new ShippedStructureFile(id.getNamespace(), mod, file)))
                        .ifError(error -> ExoticWorlds.LOGGER.error("Couldn't parse data file '{}': {}", id,
                                error.message()))));
        StructureCatalog.apply(shipped);
    }
}
