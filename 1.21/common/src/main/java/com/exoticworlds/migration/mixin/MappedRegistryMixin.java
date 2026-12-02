package com.exoticworlds.migration.mixin;

import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.migration.FormerNamespace;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

@Mixin(MappedRegistry.class)
public class MappedRegistryMixin<T> {
    @ModifyReturnValue(method = "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;",
            at = @At("RETURN"))
    private Optional<Holder.Reference<T>> exotic_worlds$getTwinById(Optional<Holder.Reference<T>> found,
            @Local(argsOnly = true) ResourceLocation id) {
        if (found.isPresent()) {
            return found;
        }

        ResourceLocation twin = FormerNamespace.twinOf(id);
        return twin == null ? found : this.exotic_worlds$getRegistry().getHolder(twin);
    }

    @ModifyReturnValue(method = "getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", at = @At("RETURN"))
    private Optional<Holder.Reference<T>> exotic_worlds$getTwinByKey(Optional<Holder.Reference<T>> found,
            @Local(argsOnly = true) ResourceKey<T> key) {
        if (found.isPresent()) {
            return found;
        }

        ResourceKey<T> twin = FormerNamespace.twinOf(key);
        return twin == null ? found : this.exotic_worlds$getRegistry().getHolder(twin);
    }

    @ModifyReturnValue(method = "get(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;", at = @At("RETURN"))
    private @Nullable T exotic_worlds$getTwinValueById(@Nullable T found, @Local(argsOnly = true) ResourceLocation id) {
        if (found != null) {
            return found;
        }

        ResourceLocation twin = FormerNamespace.twinOf(id);
        return twin == null ? found : this.exotic_worlds$getRegistry().get(twin);
    }

    @ModifyReturnValue(method = "get(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;", at = @At("RETURN"))
    private @Nullable T exotic_worlds$getTwinValueByKey(@Nullable T found, @Local(argsOnly = true) ResourceKey<T> key) {
        if (found != null) {
            return found;
        }

        ResourceKey<T> twin = FormerNamespace.twinOf(key);
        return twin == null ? found : this.exotic_worlds$getRegistry().get(twin);
    }

    @ModifyReturnValue(method = "containsKey(Lnet/minecraft/resources/ResourceLocation;)Z", at = @At("RETURN"))
    private boolean exotic_worlds$containsTwinById(boolean found, @Local(argsOnly = true) ResourceLocation id) {
        if (found) {
            return true;
        }

        ResourceLocation twin = FormerNamespace.twinOf(id);
        return twin != null && this.exotic_worlds$getRegistry().containsKey(twin);
    }

    @ModifyReturnValue(method = "containsKey(Lnet/minecraft/resources/ResourceKey;)Z", at = @At("RETURN"))
    private boolean exotic_worlds$containsTwinByKey(boolean found, @Local(argsOnly = true) ResourceKey<T> key) {
        if (found) {
            return true;
        }

        ResourceKey<T> twin = FormerNamespace.twinOf(key);
        return twin != null && this.exotic_worlds$getRegistry().containsKey(twin);
    }

    @Unique
    @SuppressWarnings("unchecked")
    private MappedRegistry<T> exotic_worlds$getRegistry() {
        return (MappedRegistry<T>) (Object) this;
    }
}
