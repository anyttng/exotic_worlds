package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class StructureFilesReloadListener extends SimpleJsonResourceReloadListener<StructureFile> {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(ExoticWorlds.MODID, StructureFile.NAME);

    public StructureFilesReloadListener() {
        super(StructureFile.CODEC, FileToIdConverter.json(StructureFile.DIRECTORY));
    }

    @Override
    protected void apply(Map<Identifier, StructureFile> files, ResourceManager manager, ProfilerFiller profiler) {
        List<ShippedStructureFile> shipped = new ArrayList<>();
        files.forEach((id, file) -> ShippedStructureFile.modOf(id.getPath())
                .ifPresent(mod -> shipped.add(new ShippedStructureFile(id.getNamespace(), mod, file))));
        StructureCatalog.apply(shipped);
    }
}
