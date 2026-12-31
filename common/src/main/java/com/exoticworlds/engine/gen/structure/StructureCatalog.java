package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.platform.Platforms;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;

public final class StructureCatalog {
    private static final Comparator<String> VANILLA_FIRST = Comparator
            .comparing((String namespace) -> !ResourceKeys.VANILLA_NAMESPACE.equals(namespace))
            .thenComparing(Comparator.naturalOrder());
    private static final int SMALLEST_GROUP = 2;

    private static volatile StructureCatalog current = of(Map.of(), StructureCatalog::modNameOf);

    private final Map<String, StructureFile> files;
    private final Map<ResourceKey<Structure>, Component> titles;
    private final Function<String, Optional<String>> modNames;

    private StructureCatalog(Map<String, StructureFile> files, Map<ResourceKey<Structure>, Component> titles,
            Function<String, Optional<String>> modNames) {
        this.files = files;
        this.titles = titles;
        this.modNames = modNames;
    }

    record Listed(ResourceKey<Structure> structure, ResourceKey<StructureSet> set) {
    }

    private static final class SectionBuilder {
        private final List<StructureSection.Offer> loose = new ArrayList<>();
        private final List<StructureSection.Group> groups = new ArrayList<>();

        private void add(Component title, List<StructureSection.Offer> offers) {
            if (offers.size() < SMALLEST_GROUP) {
                this.loose.addAll(offers);
            } else {
                this.groups.add(new StructureSection.Group(Optional.of(title), offers));
            }
        }

        private List<StructureSection.Group> build() {
            List<StructureSection.Group> built = new ArrayList<>();
            if (!this.loose.isEmpty()) {
                built.add(new StructureSection.Group(Optional.empty(), this.loose));
            }

            built.addAll(this.groups);
            return built;
        }
    }

    public static StructureCatalog get() {
        return current;
    }

    public static void apply(List<ShippedStructureFile> shipped) {
        current = of(ShippedStructureFile.merge(shipped), StructureCatalog::modNameOf);
    }

    private static Optional<String> modNameOf(String namespace) {
        return Platforms.get().modName(namespace);
    }

    static StructureCatalog of(Map<String, StructureFile> filesByNamespace,
            Function<String, Optional<String>> modNames) {
        Map<String, StructureFile> sorted = new TreeMap<>(VANILLA_FIRST);
        sorted.putAll(filesByNamespace);
        Map<ResourceKey<Structure>, String> owners = new HashMap<>();
        Map<ResourceKey<Structure>, Component> titles = new HashMap<>();
        Map<String, StructureFile> files = new TreeMap<>(VANILLA_FIRST);
        sorted.forEach((namespace, file) -> files.put(namespace, file.keeping(entry -> {
            String owner = owners.putIfAbsent(entry.id(), namespace);
            if (owner != null) {
                if (!owner.equals(namespace)) {
                    ExoticWorlds.LOGGER.warn("[ew/structures] repeated structure={} kept={} dropped={}",
                            ResourceKeys.toIdText(entry.id()), owner, namespace);
                }

                return false;
            }

            entry.title().ifPresent(title -> titles.put(entry.id(), title));
            return true;
        })));
        return new StructureCatalog(files, titles, modNames);
    }

    public Component getTitle(ResourceKey<Structure> structure) {
        Component title = this.titles.get(structure);
        return title != null ? title : Component.literal(IdWords.of(structure));
    }

    List<StructureSection> sectionsOf(List<Listed> listed) {
        Map<ResourceKey<Structure>, ResourceKey<StructureSet>> remaining = new LinkedHashMap<>();
        listed.stream()
                .sorted(Comparator.comparing((Listed entry) -> ResourceKeys.toIdText(entry.structure()))
                        .thenComparing(entry -> ResourceKeys.toIdText(entry.set())))
                .forEach(entry -> remaining.putIfAbsent(entry.structure(), entry.set()));

        Map<String, SectionBuilder> sections = new TreeMap<>(VANILLA_FIRST);
        this.files.forEach((namespace, file) -> {
            SectionBuilder section = sections.computeIfAbsent(namespace, key -> new SectionBuilder());
            section.loose.addAll(takeListed(file.structures(), remaining));
            file.groups().forEach(group -> section.add(group.title(), takeListed(group.structures(), remaining)));
        });
        addUnnamed(remaining, sections);
        return sections.entrySet().stream()
                .map(section -> new StructureSection(titleOf(section.getKey()), section.getValue().build()))
                .filter(section -> !section.groups().isEmpty())
                .toList();
    }

    private void addUnnamed(Map<ResourceKey<Structure>, ResourceKey<StructureSet>> remaining,
            Map<String, SectionBuilder> sections) {
        Map<String, Map<ResourceKey<StructureSet>, List<StructureSection.Offer>>> bySet = new LinkedHashMap<>();
        remaining.forEach((structure, set) -> bySet
                .computeIfAbsent(ResourceKeys.getNamespace(structure), key -> new LinkedHashMap<>())
                .computeIfAbsent(set, key -> new ArrayList<>())
                .add(offerOf(structure)));
        bySet.forEach((namespace, sets) -> {
            SectionBuilder section = sections.computeIfAbsent(namespace, key -> new SectionBuilder());
            sets.forEach((set, offers) -> section.add(Component.literal(IdWords.of(set)), offers));
        });
    }

    private List<StructureSection.Offer> takeListed(List<StructureFile.Entry> entries,
            Map<ResourceKey<Structure>, ResourceKey<StructureSet>> remaining) {
        return entries.stream()
                .filter(entry -> remaining.remove(entry.id()) != null)
                .map(entry -> offerOf(entry.id()))
                .toList();
    }

    private StructureSection.Offer offerOf(ResourceKey<Structure> structure) {
        return new StructureSection.Offer(structure, getTitle(structure));
    }

    private Component titleOf(String namespace) {
        StructureFile file = this.files.get(namespace);
        @Nullable Component title = file == null ? null : file.title().orElse(null);
        return title != null
                ? title
                : Component.literal(this.modNames.apply(namespace).orElseGet(() -> IdWords.of(namespace)));
    }
}
