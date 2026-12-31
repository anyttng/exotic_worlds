package com.exoticworlds.engine.noise.check;

import java.util.function.Predicate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class CommandPermissions {
    public static Predicate<CommandSourceStack> gamemasterCheck() {
        return source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    public static boolean isGamemaster(ServerPlayer player) {
        return player.hasPermissions(Commands.LEVEL_GAMEMASTERS);
    }

    public static boolean isGamemasterOrOwner(ServerPlayer player) {
        return isGamemaster(player) || player.level().getServer().isSingleplayerOwner(player.getGameProfile());
    }

    private CommandPermissions() {
    }
}
