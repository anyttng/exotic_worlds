package com.exoticworlds.compat.loconautics.mixin;

import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.loconautics.AnchoredRail;
import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.level.CurrentServer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.sable.SubLevelData;
import com.lycoris.loconautics.trainphysics.portal.PortalFrame;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNode;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = RailCarriage.class, remap = false)
public abstract class RailCarriageMixin implements AnchoredRail {
    @Shadow
    @Final
    private TravellingPoint leading;

    @Shadow
    private PortalFrame portal;

    @Unique
    private @Nullable UUID exotic_worlds$bodyId;

    @Unique
    private @Nullable RailCarriage exotic_worlds$carRail;

    @Unique
    private @Nullable Vec3 exotic_worlds$anchorPoint;

    @Shadow
    private static ResourceKey<Level> dimOf(TrackEdge edge) {
        throw new AssertionError();
    }

    @Shadow
    public abstract Vec3 leadingPos();

    @Override
    public void exotic_worlds$anchorToBody(UUID bodyId, @Nullable RailCarriage carRail) {
        this.exotic_worlds$bodyId = bodyId;
        this.exotic_worlds$carRail = carRail;
        this.exotic_worlds$anchorPoint = null;
    }

    @Override
    public void exotic_worlds$anchorToPoint(Vec3 point) {
        ServerLevel level = exotic_worlds$getHomeLevel(this.leading);
        if (level != null && exotic_worlds$getBodyPosition(level) == null) {
            this.exotic_worlds$anchorPoint = point;
        }
    }

    @ModifyReturnValue(method = {"worldPos", "railPointOf"}, at = @At("RETURN"))
    private @Nullable Vec3 exotic_worlds$seatByAnchor(@Nullable Vec3 position, TravellingPoint point) {
        if (position == null) {
            return null;
        }

        ServerLevel level = exotic_worlds$getHomeLevel(point);
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (level == null || fold == null) {
            return position;
        }

        Vec3 anchor = exotic_worlds$getAnchor(level, point);
        return anchor == null ? position : fold.nearestCopy(anchor, position);
    }

    @WrapOperation(method = "nearer", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$distanceFromNearestNode(Vec3 node, Vec3 to, Operation<Double> original,
            @Local(argsOnly = true, ordinal = 0) TrackNode first) {
        return original.call(CreateSeamFold.nearestCopy(first.getLocation().getDimension(), to, node), to);
    }

    @Unique
    private @Nullable Vec3 exotic_worlds$getAnchor(ServerLevel level, TravellingPoint point) {
        Vec3 body = exotic_worlds$getBodyPosition(level);
        if (body != null) {
            return body;
        }

        if (this.exotic_worlds$anchorPoint != null) {
            return this.exotic_worlds$anchorPoint;
        }

        RailCarriage carRail = this.exotic_worlds$carRail;
        if (carRail != null && carRail != (Object) this) {
            return carRail.leadingPos();
        }

        return point == this.leading ? null : leadingPos();
    }

    @Unique
    private @Nullable Vec3 exotic_worlds$getBodyPosition(ServerLevel level) {
        ServerSubLevel body = SubLevelData.resolve(level, this.exotic_worlds$bodyId);
        return body == null ? null : JomlVectors.read(body.logicalPose().position());
    }

    @Unique
    private @Nullable ServerLevel exotic_worlds$getHomeLevel(@Nullable TravellingPoint point) {
        MinecraftServer server = CurrentServer.get();
        if (server == null || point == null) {
            return null;
        }

        ResourceKey<Level> home = this.portal == null ? dimOf(point.edge) : this.portal.nearDim();
        return home == null ? null : server.getLevel(home);
    }
}
