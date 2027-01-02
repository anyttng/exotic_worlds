package com.exoticworlds.compat.eminus.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.eminus.cell.ColumnCoverage;
import com.eminus.cell.cache.CellHandle;
import com.eminus.mesh.MeshListener;
import com.eminus.mesh.MeshQueue;
import com.eminus.mesh.MeshService;
import com.eminus.mesh.MeshTask;
import com.eminus.mesh.output.CellMesh;
import com.exoticworlds.compat.eminus.CellFold;
import com.exoticworlds.compat.eminus.CellFoldHolder;
import com.exoticworlds.compat.eminus.CopyBuilds;
import com.exoticworlds.compat.eminus.EminusInjectionTargets;
import com.exoticworlds.compat.eminus.MeshKeys;
import com.exoticworlds.compat.eminus.MeshServiceCopies;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(MeshService.class)
public class MeshServiceMixin implements MeshServiceCopies {
    @Shadow
    @Final
    private ColumnCoverage coverage;

    @Unique
    private final CopyBuilds<CellHandle> exotic_worlds$copies = new CopyBuilds<>();

    @Override
    public CopyBuilds<CellHandle> exotic_worlds$getCopies() {
        return exotic_worlds$copies;
    }

    @Override
    public boolean exotic_worlds$tryJoin(long key, @Nullable CellHandle held, int references, long request,
            float priority, boolean isFirstMesh, long waitingSinceNanos, boolean isDrawnByGame) {
        CellFold fold = CellFoldHolder.getFold(coverage);
        if (!fold.isRepeating()) {
            return false;
        }

        long deadlineNanos = MeshQueueInvoker.exotic_worlds$getDeadlineNanos(MeshTask.carrying(key, held, references,
                request, priority, isFirstMesh, waitingSinceNanos, isDrawnByGame));
        CopyBuilds.Member<CellHandle> member = new CopyBuilds.Member<>(key, request,
                new CopyBuilds.Place(priority > MeshTask.LOWEST_PRIORITY, isDrawnByGame, isFirstMesh, deadlineNanos),
                held, references);
        if (exotic_worlds$copies.offer(fold.foldKey(key), member) != CopyBuilds.Offer.JOINED) {
            return false;
        }

        exotic_worlds$release(held, references);
        return true;
    }

    @WrapOperation(method = "leadBuild",
            at = @At(value = "INVOKE", target = EminusInjectionTargets.MESH_QUEUE_LEAD_TASK))
    private void exotic_worlds$leadTheTaskOfTheCopies(MeshQueue queue, long key, long request,
            Operation<Void> original) {
        CopyBuilds.Lead lead = exotic_worlds$copies.lead(key, request);
        original.call(queue, lead.key(), lead.request());
    }

    @WrapOperation(method = "take", at = @At(value = "INVOKE", target = EminusInjectionTargets.MESH_QUEUE_POLL))
    private @Nullable MeshTask exotic_worlds$skipAbsorbedCopies(MeshQueue queue, Operation<@Nullable MeshTask> original) {
        MeshTask task = original.call(queue);
        while (task != null && exotic_worlds$copies.trySkip(task.request())) {
            exotic_worlds$release(task.held(), task.referenceCount());
            task = original.call(queue);
        }

        if (task != null) {
            exotic_worlds$copies.taken(task.request());
        }

        return task;
    }

    @WrapOperation(method = "build", at = @At(value = "INVOKE", target = EminusInjectionTargets.MESH_LISTENER_MESHED))
    private void exotic_worlds$meshEveryCopy(MeshListener listener, CellMesh mesh, long request,
            Operation<Void> original) {
        original.call(listener, mesh, request);
        for (CopyBuilds.Member<CellHandle> copy : exotic_worlds$copies.takeDelivered(request)) {
            listener.meshed(MeshKeys.withKey(mesh, copy.key()), copy.request());
        }
    }

    @Inject(method = "drop", at = @At("HEAD"))
    private void exotic_worlds$forgetCopies(CallbackInfo ci) {
        exotic_worlds$copies.clear();
    }

    @Unique
    private void exotic_worlds$release(@Nullable CellHandle held, int references) {
        if (held != null && references > 0) {
            ((MeshService) (Object) this).release(held, references);
        }
    }
}
