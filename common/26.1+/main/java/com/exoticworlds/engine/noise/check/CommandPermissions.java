package com.exoticworlds.engine.noise.check;

import java.util.function.Predicate;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

public final class CommandPermissions {
    private static final PermissionCheck GAMEMASTER = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    public static Predicate<CommandSourceStack> gamemasterCheck() {
        return Commands.hasPermission(GAMEMASTER);
    }

    public static boolean isGamemaster(ServerPlayer player) {
        return GAMEMASTER.check(player.permissions());
    }

    public static boolean isGamemasterOrOwner(ServerPlayer player) {
        return isGamemaster(player) || player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }

    private CommandPermissions() {
    }
}
