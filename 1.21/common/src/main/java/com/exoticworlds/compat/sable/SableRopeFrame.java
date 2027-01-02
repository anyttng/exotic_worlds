package com.exoticworlds.compat.sable;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.fold.NearestCopy;

import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class SableRopeFrame {
    public interface Source {
        Collection<? extends RopePhysicsObject> getRopes(ServerLevel level);
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();

    public static void register(Source source) {
        SOURCES.add(source);
    }

    static void onGroupShifted(ServerLevel level, List<PhysicsPipelineBody> group, DeckTransformation seat) {
        Set<UUID> shifted = new HashSet<>();
        for (PhysicsPipelineBody body : group) {
            if (body instanceof ServerSubLevel subLevel) {
                shifted.add(subLevel.getUniqueId());
            }
        }

        SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (shifted.isEmpty() || system == null || fold == null) {
            return;
        }

        for (Source source : SOURCES) {
            for (RopePhysicsObject rope : List.copyOf(source.getRopes(level))) {
                followShift(system, fold, rope, shifted);
            }
        }
    }

    private static void followShift(SubLevelPhysicsSystem system, WorldFold fold, RopePhysicsObject rope,
            Set<UUID> shifted) {
        if (!(rope instanceof SableRope seamRope)) {
            return;
        }

        RopeHandle.AttachmentPoint point = shiftedPointOf(seamRope, shifted);
        if (point != null && tryReseat(system.getLevel(), fold, rope, seamRope, point) && rope.isActive()) {
            seamRope.exotic_worlds$reenterPhysics(system);
        }
    }

    public static void reenterPhysics(SubLevelPhysicsSystem system, RopePhysicsObject rope) {
        system.removeObject(rope);
        system.addObject(rope);
    }

    public static @Nullable SableConstraintEdge joinEnds(SubLevelPhysicsSystem system, WorldFold fold,
            RopePhysicsObject rope, SableRope seamRope) {
        return SeamFrame.unbound(() -> {
            ServerLevel level = system.getLevel();
            SableRopeEnd start = seamRope.exotic_worlds$getRopeEnd(RopeHandle.AttachmentPoint.START);
            SableRopeEnd end = seamRope.exotic_worlds$getRopeEnd(RopeHandle.AttachmentPoint.END);
            ServerSubLevel startBody = bodyOf(level, start);
            ServerSubLevel endBody = bodyOf(level, end);
            SableConstraintEdge edge = null;
            if (start != null && end != null && startBody != null && endBody != null && startBody != endBody) {
                SableConstraintJoin.seatIntoOneFrame(level, fold, system.getPipeline(), startBody, endBody,
                        new SableConstraintJoin.Anchors(centerOf(start), centerOf(end)));
                if (system.getPipeline() instanceof SableConstraintGraphHolder holder) {
                    edge = holder.exotic_worlds$constraintGraph().record(startBody, endBody);
                }
            }

            tryReseat(level, fold, rope, seamRope,
                    startBody == null ? RopeHandle.AttachmentPoint.END : RopeHandle.AttachmentPoint.START);
            return edge;
        });
    }

    public static Vector3dc seatPin(@Nullable WorldFold fold, List<Vector3d> points, RopeHandle.AttachmentPoint point,
            Vector3dc pin) {
        return points.isEmpty() ? pin : NearestCopy.toward(fold, chainEndOf(points, point), pin);
    }

    static RopeHandle.@Nullable AttachmentPoint shiftedPointOf(SableRope rope, Set<UUID> shifted) {
        for (RopeHandle.AttachmentPoint point : RopeHandle.AttachmentPoint.values()) {
            SableRopeEnd end = rope.exotic_worlds$getRopeEnd(point);
            if (end != null && end.body() != null && shifted.contains(end.body())) {
                return point;
            }
        }

        return null;
    }

    static boolean tryReseat(WorldFold fold, List<Vector3d> points, RopeHandle.AttachmentPoint point, Vec3 anchor) {
        if (points.isEmpty()) {
            return false;
        }

        DeckTransformation seat = fold.nearestCopyTransformation(anchor, JomlVectors.read(chainEndOf(points, point)));
        if (seat.isIdentity()) {
            return false;
        }

        for (Vector3d chainPoint : points) {
            JomlVectors.write(seat.apply(JomlVectors.read(chainPoint)), chainPoint);
        }

        return true;
    }

    private static boolean tryReseat(ServerLevel level, WorldFold fold, RopePhysicsObject rope, SableRope seamRope,
            RopeHandle.AttachmentPoint point) {
        SableRopeEnd end = seamRope.exotic_worlds$getRopeEnd(point);
        ServerSubLevel body = bodyOf(level, end);
        if (end == null || body == null) {
            return false;
        }

        Vec3 anchor = SableBodyPose.anchorInWorld(body, centerOf(end));
        return anchor != null && tryReseat(fold, rope.getPoints(), point, anchor);
    }

    private static Vector3d chainEndOf(List<Vector3d> points, RopeHandle.AttachmentPoint point) {
        return point == RopeHandle.AttachmentPoint.END ? points.getLast() : points.getFirst();
    }

    private static Vector3d centerOf(SableRopeEnd end) {
        return JomlVectors.write(Vec3.atCenterOf(end.block()), new Vector3d());
    }

    private static @Nullable ServerSubLevel bodyOf(ServerLevel level, @Nullable SableRopeEnd end) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        return end != null && end.body() != null && container != null
                && container.getSubLevel(end.body()) instanceof ServerSubLevel body ? body : null;
    }

    private SableRopeFrame() {
    }
}
