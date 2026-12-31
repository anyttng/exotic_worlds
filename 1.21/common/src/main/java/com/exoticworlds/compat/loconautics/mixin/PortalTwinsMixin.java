package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.exoticworlds.core.JomlVectors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.portal.PortalTwins;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.world.phys.Vec3;

@Mixin(value = PortalTwins.class, remap = false)
public abstract class PortalTwinsMixin {
    @ModifyExpressionValue(method = "place",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/portal/PortalFrame;toFar"
                            + "(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;"))
    private static Vector3d exotic_worlds$besideBody(Vector3d target, @Local(argsOnly = true) ServerSubLevel body) {
        Vec3 raw = JomlVectors.read(target);
        return JomlVectors.seated(target, raw,
                RailAnchors.nearestCopy(body.getLevel(), body.logicalPose().position(), raw));
    }
}
