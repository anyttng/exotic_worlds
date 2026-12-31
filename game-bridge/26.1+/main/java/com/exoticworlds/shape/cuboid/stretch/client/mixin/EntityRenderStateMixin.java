package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;
import com.exoticworlds.shape.cuboid.stretch.client.PlacedRenderState;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements PlacedRenderState {
    @Unique
    private @Nullable DrawnPlace exotic_worlds$drawnPlace;

    @Override
    public @Nullable DrawnPlace exotic_worlds$getDrawnPlace() {
        return this.exotic_worlds$drawnPlace;
    }

    @Override
    public void exotic_worlds$setDrawnPlace(@Nullable DrawnPlace place) {
        this.exotic_worlds$drawnPlace = place;
    }
}
