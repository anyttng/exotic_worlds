package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.railways.RailwaysInjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.SeamMove;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import com.railwayteam.railways.content.conductor.ConductorEntity;
import com.railwayteam.railways.util.packet.CameraMovePacket;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(CameraMovePacket.class)
public class CameraMovePacketMixin {
    @ModifyExpressionValue(method = RailwaysInjectionTargets.HANDLE_FROM_PLAYER,
            at = @At(value = "INVOKE",
                    target = "Lcom/railwayteam/railways/util/packet/CameraMovePacket;clampHorizontal(D)D",
                    ordinal = 1))
    private double exotic_worlds$moveBesideConductor(double clientZ, @Local(argsOnly = true) ServerPlayer sender,
            @Local ConductorEntity conductor, @Local(ordinal = 0) LocalDoubleRef x) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(conductor.level());
        if (fold == null) {
            return clientZ;
        }

        Vec3 seated = SeamMove.besideEntity(sender, fold, conductor, x.get(), clientZ);
        Vec3 firstGood = fold.nearestCopy(seated,
                new Vec3(conductor.firstGoodX, conductor.firstGoodY, conductor.firstGoodZ));
        Vec3 lastGood = fold.nearestCopy(seated,
                new Vec3(conductor.lastGoodX, conductor.lastGoodY, conductor.lastGoodZ));
        conductor.firstGoodX = firstGood.x;
        conductor.firstGoodZ = firstGood.z;
        conductor.lastGoodX = lastGood.x;
        conductor.lastGoodZ = lastGood.z;
        x.set(seated.x);
        return seated.z;
    }
}
