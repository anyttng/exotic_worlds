package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.network.chat.Component;

public record ShippedStructureFile(String shipper, String mod, StructureFile file) {
    private static final Comparator<ShippedStructureFile> OWN_FIRST_OURS_LAST = Comparator
            .comparing((ShippedStructureFile shipped) -> !shipped.shipper.equals(shipped.mod))
            .thenComparing(shipped -> shipped.shipper.equals(ExoticWorlds.MODID))
            .thenComparing(ShippedStructureFile::shipper);

    public static Optional<String> modOf(String path) {
        return path.startsWith(StructureFile.FOLDER)
                ? Optional.of(path.substring(StructureFile.FOLDER.length()))
                : Optional.empty();
    }

    static Map<String, StructureFile> merge(List<ShippedStructureFile> shipped) {
        Map<String, StructureFile> byMod = new LinkedHashMap<>();
        shipped.stream().sorted(OWN_FIRST_OURS_LAST)
                .forEach(next -> byMod.merge(next.mod, next.file, ShippedStructureFile::join));
        return byMod;
    }

    private static StructureFile join(StructureFile first, StructureFile next) {
        List<StructureFile.Entry> structures = new ArrayList<>(first.structures());
        structures.addAll(next.structures());
        Map<Component, List<StructureFile.Entry>> groups = new LinkedHashMap<>();
        for (StructureFile file : List.of(first, next)) {
            file.groups().forEach(group -> groups.computeIfAbsent(group.title(), title -> new ArrayList<>())
                    .addAll(group.structures()));
        }

        return new StructureFile(first.title().or(next::title), structures, groups.entrySet().stream()
                .map(group -> new StructureFile.Group(group.getKey(), group.getValue()))
                .toList());
    }
}
