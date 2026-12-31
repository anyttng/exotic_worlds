package com.exoticworlds.shape.cuboid.stretch.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.entity.state.GuardianRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

public final class EntityStatePlacer {
    public static void place(EntityRenderState state, Entity entity, float partialTicks) {
        DrawnPlace place = StretchedEntities.placeOf(entity, partialTicks);
        ((PlacedRenderState) state).exotic_worlds$setDrawnPlace(place);
        if (place == null) {
            return;
        }

        placeLeashes(state, place, entity, partialTicks);
        placeOwnLink(state, place, entity, partialTicks);
    }

    private static void placeLeashes(EntityRenderState state, DrawnPlace place, Entity entity, float partialTicks) {
        Entity holder = entity instanceof Leashable leashable ? leashable.getLeashHolder() : null;
        if (state.leashStates == null || holder == null) {
            return;
        }

        DrawnPlace holderPlace = StretchedEntities.placeOf(holder, partialTicks);
        for (EntityRenderState.LeashState leash : state.leashStates) {
            leash.end = StretchedEntities.linkEnd(place, holderPlace, leash.end);
        }
    }

    private static void placeOwnLink(EntityRenderState state, DrawnPlace place, Entity entity, float partialTicks) {
        Vec3 start = entity.getPosition(partialTicks);
        switch (state) {
            case FishingHookRenderState hook when entity instanceof FishingHook line && line.getPlayerOwner() != null ->
                    hook.lineOriginOffset = linkOffset(place,
                            StretchedEntities.placeOf(line.getPlayerOwner(), partialTicks), start, hook.lineOriginOffset);
            case GuardianRenderState guardian when entity instanceof Guardian attacker
                    && attacker.getActiveAttackTarget() != null && guardian.attackTargetPosition != null ->
                    guardian.attackTargetPosition = StretchedEntities.linkEnd(place,
                            StretchedEntities.placeOf(attacker.getActiveAttackTarget(), partialTicks),
                            guardian.attackTargetPosition);
            case EndCrystalRenderState crystal when crystal.beamOffset != null ->
                    crystal.beamOffset = linkOffset(place, StretchedEntities.placeAt(start.add(crystal.beamOffset)),
                            start, crystal.beamOffset);
            case EnderDragonRenderState dragon when entity instanceof EnderDragon healed
                    && healed.nearestCrystal != null && dragon.beamOffset != null ->
                    dragon.beamOffset = linkOffset(place,
                            StretchedEntities.placeOf(healed.nearestCrystal, partialTicks), start, dragon.beamOffset);
            case DisplayEntityRenderState display ->
                    display.cameraYRot = StretchedEntities.cameraYawSeenFrom(place, display.cameraYRot);
            default -> {
            }
        }
    }

    private static Vec3 linkOffset(DrawnPlace place, @Nullable DrawnPlace endPlace, Vec3 start, Vec3 offset) {
        return StretchedEntities.linkEnd(place, endPlace, start.add(offset)).subtract(start);
    }

    private EntityStatePlacer() {
    }
}
