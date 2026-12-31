package com.exoticworlds.engine.gen.structure;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.accessors.AddedStartsHolder;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.engine.ChatPrefix;
import com.exoticworlds.engine.level.CurrentServer;
import com.exoticworlds.engine.noise.check.CommandPermissions;
import com.exoticworlds.engine.noise.check.SeamNoticeRecord;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class UnplacedNotice {
    private static final String MESSAGE_KEY = "chat.exotic_worlds.structures.unplaced";
    private static final String DIMENSION_KEY_PREFIX = "gui.exotic_worlds.world_shape_settings.dimension.";
    private static final Map<ResourceKey<Level>, String> DIMENSION_NAMES =
            Map.of(Level.OVERWORLD, "overworld", Level.NETHER, "nether", Level.END, "end");
    private static final String FINGERPRINT_PREFIX = "structure ";
    private static final String FINGERPRINT_SEPARATOR = " in ";

    static void announce() {
        MinecraftServer server = CurrentServer.get();
        if (server != null) {
            server.execute(() -> List.copyOf(server.getPlayerList().getPlayers()).forEach(UnplacedNotice::hintTo));
        }
    }

    public static void hintTo(ServerPlayer player) {
        if (!CommandPermissions.isGamemasterOrOwner(player)) {
            return;
        }

        MinecraftServer server = player.level().getServer();
        SeamNoticeRecord record = SeamNoticeRecord.of(server);
        for (ServerLevel level : server.getAllLevels()) {
            List<ResourceKey<Structure>> unseen = unplacedIn(level).stream()
                    .filter(structure -> !record.isShown(fingerprintOf(level, structure)))
                    .toList();
            if (unseen.isEmpty()) {
                continue;
            }

            player.sendSystemMessage(messageOf(level.dimension(), unseen));
            record.add(unseen.stream().map(structure -> fingerprintOf(level, structure)).toList());
            ExoticWorlds.LOGGER.info("[ew/structures] notice player={} dimension={} unplaced={}",
                    player.getName().getString(), ResourceKeys.toIdText(level.dimension()),
                    unseen.stream().map(ResourceKeys::toIdText).toList());
        }
    }

    private static List<ResourceKey<Structure>> unplacedIn(ServerLevel level) {
        AddedStartsHolder holder = (AddedStartsHolder) (Object) level.getChunkSource().getGeneratorState();
        @Nullable AddedStructureStarts starts = holder.exotic_worlds$getAddedStarts();
        return starts == null ? List.of() : starts.getUnplaced();
    }

    private static Component messageOf(ResourceKey<Level> dimension, List<ResourceKey<Structure>> structures) {
        List<Component> titles = structures.stream().map(StructureCatalog.get()::getTitle).toList();
        return ChatPrefix.prefixed(Component.translatable(MESSAGE_KEY,
                ComponentUtils.formatList(titles, ComponentUtils.DEFAULT_SEPARATOR), nameOf(dimension)));
    }

    private static Component nameOf(ResourceKey<Level> dimension) {
        String name = DIMENSION_NAMES.get(dimension);
        return name == null
                ? Component.literal(ResourceKeys.toIdText(dimension))
                : Component.translatable(DIMENSION_KEY_PREFIX + name);
    }

    private static String fingerprintOf(ServerLevel level, ResourceKey<Structure> structure) {
        return FINGERPRINT_PREFIX + ResourceKeys.toIdText(structure) + FINGERPRINT_SEPARATOR
                + ResourceKeys.toIdText(level.dimension());
    }

    private UnplacedNotice() {
    }
}
