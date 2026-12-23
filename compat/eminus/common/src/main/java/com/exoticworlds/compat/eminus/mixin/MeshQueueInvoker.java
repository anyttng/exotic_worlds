package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import com.eminus.mesh.MeshQueue;
import com.eminus.mesh.MeshTask;

@Mixin(MeshQueue.class)
public interface MeshQueueInvoker {
    @Invoker("deadlineNanos")
    static long exotic_worlds$getDeadlineNanos(MeshTask task) {
        throw new AssertionError();
    }
}
