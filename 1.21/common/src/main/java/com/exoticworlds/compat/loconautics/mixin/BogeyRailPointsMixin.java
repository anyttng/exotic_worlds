package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.visual.BogeyRailPoints;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;

import dev.ryanhcode.sable.sublevel.ClientSubLevel;

import net.minecraft.world.phys.Vec3;

@Mixin(value = BogeyRailPoints.class, remap = false)
public abstract class BogeyRailPointsMixin {
    @Shadow
    private static Vector3d drawnCenter(ClientSubLevel body, AbstractBogeyBlockEntity bogey) {
        throw new AssertionError();
    }

    @ModifyExpressionValue(method = {"chordAt", "slideUnderBody"},
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/visual/BogeyRailPoints;worldPos"
                            + "(Lcom/simibubi/create/content/trains/entity/TravellingPoint;"
                            + "Lcom/simibubi/create/content/trains/graph/TrackGraph;)Lnet/minecraft/world/phys/Vec3;"))
    private static @Nullable Vec3 exotic_worlds$railPointNearDrawnBogey(@Nullable Vec3 point,
            @Local(argsOnly = true) AbstractBogeyBlockEntity bogey, @Local(argsOnly = true) ClientSubLevel body) {
        if (point == null || body == null) {
            return point;
        }

        return RailAnchors.nearestCopy(bogey.getLevel(), drawnCenter(body, bogey), point);
    }
}
