package com.exoticworlds.compat.railways.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.content.roller_extensions.TrackReplacePaver;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.contraptions.actors.roller.PaveTask;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;

import net.minecraft.core.BlockPos;

@Mixin(TrackReplacePaver.class)
public class TrackReplacePaverMixin {
    @ModifyVariable(method = "pave", at = @At("HEAD"), argsOnly = true)
    private static BlockPos exotic_worlds$rollerInTheConnectionsFrame(BlockPos pos,
            @Local(argsOnly = true) MovementContext context) {
        return CreateSeamFold.canonicalOnServer(context.world, pos);
    }

    @ModifyVariable(method = "pave", at = @At("HEAD"), argsOnly = true)
    private static @Nullable PaveTask exotic_worlds$heightsInTheConnectionsFrame(@Nullable PaveTask heights,
            @Local(argsOnly = true) MovementContext context) {
        WorldFold fold = CreateSeamFold.getWrappedFold(context.world, null);
        if (heights == null || fold == null) {
            return heights;
        }

        PaveTask canonical = new PaveTask(heights.getHorizontalInterval().getFirst(),
                heights.getHorizontalInterval().getSecond());
        for (Couple<Integer> column : heights.keys()) {
            BlockPos folded = fold.fold(new BlockPos(column.getFirst(), 0, column.getSecond()));
            canonical.put(folded.getX(), folded.getZ(), heights.get(column));
        }

        return canonical;
    }
}
