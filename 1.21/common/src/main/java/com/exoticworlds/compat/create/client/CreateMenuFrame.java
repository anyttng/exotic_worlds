package com.exoticworlds.compat.create.client;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.ThreadScope;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

// Folded on read, since FactoryPanelBehaviour.at refuses a canonical position at its isLoaded gate before any lookup.
public final class CreateMenuFrame {
    private static final ThreadScope<Frame> PAYLOAD_FRAME = new ThreadScope<>();

    public record Frame(WorldFold fold, BlockPos anchor) {
    }

    public static <T> T readingPayload(Supplier<T> read) {
        return PAYLOAD_FRAME.with(resolve(), read);
    }

    public static @Nullable Frame suspend() {
        return PAYLOAD_FRAME.getCurrent() == null ? null : PAYLOAD_FRAME.enter(null);
    }

    public static void resume(@Nullable Frame suspended) {
        if (suspended != null) {
            PAYLOAD_FRAME.exit(suspended);
        }
    }

    public static BlockPos fold(BlockPos canonical) {
        Frame frame = PAYLOAD_FRAME.getCurrent();
        if (frame == null) {
            return canonical;
        }

        return frame.fold().nearestCopy(frame.anchor(), canonical);
    }

    private static @Nullable Frame resolve() {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            return null;
        }

        WorldFold fold = WorldLoopAttachments.getWrappedClientBoundsFold(level);
        return fold == null ? null : new Frame(fold, player.blockPosition());
    }

    private CreateMenuFrame() {
    }
}
