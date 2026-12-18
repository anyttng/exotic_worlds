package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.engine.gen.DimensionChoicesCommand;
import com.exoticworlds.engine.noise.check.SeamCommand;
import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

@Mixin(Commands.class)
public class CommandsMixin {
    @Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void exotic_worlds$registerCommands(CommandDispatcher<CommandSourceStack> dispatcher,
            Commands.CommandSelection selection, CommandBuildContext context, CallbackInfo ci) {
        DimensionChoicesCommand.register(dispatcher);
        SeamCommand.register(dispatcher);
    }
}
