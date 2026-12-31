package com.exoticworlds.compat.electroenergetics.mixin;

import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.george_vi.electroenergetics.content.railway_electrification.pantograph.PantographBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.exoticworlds.compat.electroenergetics.ElectroEnergeticsInjectionTargets;
import com.exoticworlds.compat.electroenergetics.WireSpan;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PantographBlockEntity.class, remap = false)
public abstract class PantographBlockEntityMixin {
    @Unique
    private static final String WIRE_START = "exotic_worlds$wireStart";
    @Unique
    private static final String CATENARY_START = "Lcom/george_vi/electroenergetics/content/railway_electrification/"
            + "catenary/CatenaryConnection;getStartPos()Lnet/minecraft/world/phys/Vec3;";
    @Unique
    private static final String CATENARY_END = "Lcom/george_vi/electroenergetics/content/railway_electrification/"
            + "catenary/CatenaryConnection;getEndingPos()Lnet/minecraft/world/phys/Vec3;";
    @Unique
    private static final int POSITION_TRANSFORM = 0;

    @ModifyExpressionValue(method = "handleOnServer",
            at = @At(value = "INVOKE", target = ElectroEnergeticsInjectionTargets.NODE_GET_POSITION, ordinal = 0))
    private Vec3 exotic_worlds$wireStartBesideCollector(Vec3 start, @Local(name = "inWorldPos") Vec3 collector,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        seated.set(WireSpan.seatIfPresent(((BlockEntity) (Object) this).getLevel(), collector, start));
        return seated.get();
    }

    @ModifyExpressionValue(method = "handleOnServer",
            at = @At(value = "INVOKE", target = ElectroEnergeticsInjectionTargets.NODE_GET_POSITION, ordinal = 1))
    private @Nullable Vec3 exotic_worlds$wireEndBesideStart(@Nullable Vec3 end,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        return WireSpan.seatIfPresent(((BlockEntity) (Object) this).getLevel(), seated.get(), end);
    }

    @ModifyExpressionValue(method = "handleOnClient",
            at = @At(value = "INVOKE", target = ElectroEnergeticsInjectionTargets.NODE_GET_POSITION, ordinal = 0))
    private Vec3 exotic_worlds$clientWireStartBesideCollector(Vec3 start,
            @Local(argsOnly = true, ordinal = POSITION_TRANSFORM) UnaryOperator<Vec3> toWorld,
            @Local(name = "pantographPos") Vec3 head,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        seated.set(WireSpan.seatOnClientIfPresent(this.exotic_worlds$level(), toWorld.apply(head), start));
        return seated.get();
    }

    @ModifyExpressionValue(method = "handleOnClient",
            at = @At(value = "INVOKE", target = ElectroEnergeticsInjectionTargets.NODE_GET_POSITION, ordinal = 1))
    private @Nullable Vec3 exotic_worlds$clientWireEndBesideStart(@Nullable Vec3 end,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        return WireSpan.seatOnClientIfPresent(this.exotic_worlds$level(), seated.get(), end);
    }

    @ModifyExpressionValue(method = "handleOnClient", at = @At(value = "INVOKE", target = CATENARY_START))
    private Vec3 exotic_worlds$clientCatenaryStartBesideCollector(Vec3 start,
            @Local(argsOnly = true, ordinal = POSITION_TRANSFORM) UnaryOperator<Vec3> toWorld,
            @Local(name = "pantographPos") Vec3 head,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        seated.set(WireSpan.seatOnClientIfPresent(this.exotic_worlds$level(), toWorld.apply(head), start));
        return seated.get();
    }

    @ModifyExpressionValue(method = "handleOnClient", at = @At(value = "INVOKE", target = CATENARY_END))
    private @Nullable Vec3 exotic_worlds$clientCatenaryEndBesideStart(@Nullable Vec3 end,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        return WireSpan.seatOnClientIfPresent(this.exotic_worlds$level(), seated.get(), end);
    }

    @Unique
    private Level exotic_worlds$level() {
        return ((BlockEntity) (Object) this).getLevel();
    }

    @ModifyExpressionValue(method = "handleOnServer", at = @At(value = "INVOKE", target = CATENARY_START))
    private Vec3 exotic_worlds$catenaryStartBesideCollector(Vec3 start, @Local(name = "inWorldPos") Vec3 collector,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        seated.set(WireSpan.seatIfPresent(((BlockEntity) (Object) this).getLevel(), collector, start));
        return seated.get();
    }

    @ModifyExpressionValue(method = "handleOnServer", at = @At(value = "INVOKE", target = CATENARY_END))
    private @Nullable Vec3 exotic_worlds$catenaryEndBesideStart(@Nullable Vec3 end,
            @Share(WIRE_START) LocalRef<Vec3> seated) {
        return WireSpan.seatIfPresent(((BlockEntity) (Object) this).getLevel(), seated.get(), end);
    }
}
