package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.core.JomlVectors;
import com.lycoris.loconautics.trainphysics.portal.PortalFrame;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PortalFrame.class, remap = false)
public abstract class PortalFrameMixin {
    @Shadow
    @Final
    private ResourceKey<Level> nearDim;

    @Shadow
    @Final
    private ResourceKey<Level> farDim;

    @Shadow
    @Final
    private Vec3 nearPoint;

    @Shadow
    @Final
    private Vec3 farPoint;

    @ModifyVariable(method = "depth(Lnet/minecraft/world/phys/Vec3;)D", at = @At("HEAD"), argsOnly = true)
    private Vec3 exotic_worlds$depthFromNearestCopy(Vec3 near) {
        return CreateSeamFold.nearestCopy(this.nearDim, this.nearPoint, near);
    }

    @ModifyVariable(method = {"depth(Lorg/joml/Vector3dc;)D", "toFar(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;"},
            at = @At("HEAD"), argsOnly = true)
    private Vector3dc exotic_worlds$besideNearPoint(Vector3dc near) {
        Vec3 raw = JomlVectors.read(near);
        return JomlVectors.seated(near, raw, CreateSeamFold.nearestCopy(this.nearDim, this.nearPoint, raw));
    }

    @ModifyVariable(method = "toNear(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;", at = @At("HEAD"), argsOnly = true)
    private Vector3dc exotic_worlds$besideFarPoint(Vector3dc far) {
        Vec3 raw = JomlVectors.read(far);
        return JomlVectors.seated(far, raw, CreateSeamFold.nearestCopy(this.farDim, this.farPoint, raw));
    }
}
