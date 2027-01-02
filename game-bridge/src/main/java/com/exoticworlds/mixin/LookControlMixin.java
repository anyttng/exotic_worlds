package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.NavigationShifter;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.SeamTransform;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = InjectionTargets.LOOK_CONTROL)
public class LookControlMixin implements NavigationShifter {
    @Shadow
    @Final
    protected Mob mob;

    @Shadow
    protected double wantedX;

    @Shadow
    protected double wantedZ;

    @WrapMethod(method = "setLookAt(DDDFF)V")
    private void exotic_worlds$lookThroughSeam(double x, double y, double z, float yMaxRotSpeed, float xMaxRotAngle,
            Operation<Void> original) {
        Vec3 nearest = SeamSteering.nearestCopy(this.mob, new Vec3(x, y, z));
        original.call(nearest.x, y, nearest.z, yMaxRotSpeed, xMaxRotAngle);
    }

    @Override
    public void exotic_worlds$carry(DeckTransformation lap) {
        SeamTransform move = lap.blockTransform();
        double fromX = this.wantedX;
        double fromZ = this.wantedZ;
        this.wantedX = move.applyX(fromX, fromZ);
        this.wantedZ = move.applyZ(fromX, fromZ);
    }
}
