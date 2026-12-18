package com.exoticworlds.mixin;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.fold.ChunkViewSweep;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;

@Mixin(ChunkTrackingView.class)
public interface ChunkTrackingViewMixin {
    @Inject(method = "difference", at = @At("HEAD"), cancellable = true)
    private static void exotic_worlds$differenceWrapped(ChunkTrackingView from, ChunkTrackingView to,
            Consumer<ChunkPos> onEnter, Consumer<ChunkPos> onLeave, CallbackInfo ci) {
        if (!(from instanceof ChunkTrackingView.Positioned previous) || !(to instanceof ChunkTrackingView.Positioned next)) {
            return;
        }

        WorldFold fold = ((FoldHolder) (Object) next).exotic_worlds$getFold();
        if (!fold.isWrapped()) {
            return;
        }

        ci.cancel();

        if (previous.equals(next)) {
            return;
        }

        ChunkViewSweep sweep = ChunkViewSweep.between(
                fold, previous.center(), previous.viewDistance(), next.center(), next.viewDistance());

        if (!(sweep instanceof ChunkViewSweep.OverBoth box)) {
            previous.forEach(onLeave);
            next.forEach(onEnter);
            return;
        }

        LongSet visited = new LongOpenHashSet();

        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                ChunkPos pos = fold.foldFrom(previous.center(), new ChunkPos(x, z));
                if (!visited.add(ChunkPositions.pack(pos))) {
                    continue;
                }

                boolean saw = previous.contains(ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
                boolean sees = next.contains(ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
                if (saw == sees) {
                    continue;
                }

                if (sees) {
                    onEnter.accept(pos);
                } else {
                    onLeave.accept(pos);
                }
            }
        }
    }
}
