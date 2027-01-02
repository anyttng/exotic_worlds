package com.exoticworlds.compat.create.client;

import java.util.Collection;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.client.ClientFrame;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.fold.FoldedCopies;
import com.exoticworlds.engine.fold.NearestCopy;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CreateClientFrame {
    public static BlockPos nearestCopy(@Nullable Level level, BlockPos canonical) {
        return level != null && ClientFrame.isClientLevel(level) ? inViewerFrame(canonical) : canonical;
    }

    public static Collection<BlockPos> nearestCopies(@Nullable BlockGetter world, Collection<BlockPos> canonical) {
        return world instanceof Level level && ClientFrame.isClientLevel(level)
                ? FoldedCopies.of(canonical, CreateClientFrame::inViewerFrame)
                : canonical;
    }

    public static BlockPos inViewerFrame(Vec3i canonical) {
        return ClientFrame.nearestToPlayer(NearestCopy.asBlockPos(canonical));
    }

    public static DeckTransformation inViewerFrameTransformation(BlockPos canonical) {
        return ClientFrame.nearestCopyTransformation(canonical);
    }

    public static @Nullable BlockPos heldInViewerFrame(BlockPos canonical) {
        return ClientFrame.heldCopy(canonical);
    }

    public static Vec3 nearestCopy(@Nullable Vec3 anchor, Vec3 target) {
        return Objects.requireNonNull(ClientFrame.nearestCopy(anchor, target), "a target has a nearest copy");
    }

    public static Vec3 inFrameOf(@Nullable Vec3 anchor, Vec3 point) {
        WorldFold fold = ClientFrame.getFold();
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (fold == null || anchor == null || camera == null) {
            return point;
        }

        return CreateSeamFold.inFrameOf(fold, camera.getEyePosition(), anchor, point);
    }

    public static AABB nearestCopyOrientedToward(@Nullable Vec3 anchor, AABB box) {
        return anchor == null ? box : FoldedBoxQuery.toward(ClientFrame.getFold(), anchor, box);
    }

    private CreateClientFrame() {
    }
}
