package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.client.CreateClientFrame;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.railwayteam.railways.content.switches.TrackSwitchDebugVisualizer;
import com.zurrtum.create.client.catnip.outliner.Outline;
import com.zurrtum.create.client.catnip.outliner.Outliner;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(TrackSwitchDebugVisualizer.class)
public class TrackSwitchDebugVisualizerMixin {
    @Unique
    private static final String SHOW_LINE = "Lcom/zurrtum/create/client/catnip/outliner/Outliner;showLine"
            + "(Ljava/lang/Object;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)"
            + "Lcom/zurrtum/create/client/catnip/outliner/Outline$OutlineParams;";

    @WrapOperation(method = "visualizeSwitchExits", at = @At(value = "INVOKE", target = SHOW_LINE))
    private static Outline.OutlineParams exotic_worlds$exitLineBesideViewer(Outliner outliner, Object slot,
            Vec3 junction, Vec3 exit, Operation<Outline.OutlineParams> original) {
        return original.call(outliner, slot, CreateClientFrame.inFrameOf(junction, junction),
                CreateClientFrame.inFrameOf(junction, CreateClientFrame.nearestCopy(junction, exit)));
    }

    @WrapOperation(method = "visualizePotentialLocations",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR, ordinal = 0))
    private static double exotic_worlds$nodeToCameraThroughSeam(Vec3 node, Vec3 camera, Operation<Double> original) {
        return original.call(CreateClientFrame.nearestCopy(camera, node), camera);
    }

    @WrapOperation(method = "visualizePotentialLocations",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$neighborDirectionThroughSeam(Vec3 neighbor, Vec3 junction,
            Operation<Vec3> original) {
        return original.call(CreateClientFrame.nearestCopy(junction, neighbor), junction);
    }

    @WrapOperation(method = "visualizePotentialLocations",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;ofSize"
                            + "(Lnet/minecraft/world/phys/Vec3;DDD)Lnet/minecraft/world/phys/AABB;"))
    private static AABB exotic_worlds$junctionBoxBesideViewer(Vec3 center, double sizeX, double sizeY, double sizeZ,
            Operation<AABB> original) {
        return original.call(CreateClientFrame.inFrameOf(center, center), sizeX, sizeY, sizeZ);
    }
}
