package com.exoticworlds.mixin;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryPosition;
import net.minecraft.client.gui.components.debug.DebugFact;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

@Mixin(DebugEntryPosition.class)
public class DebugEntryPositionMixin {
    @Unique
    private static final String XYZ_FACT = "XYZ";

    @Unique
    private static final String BLOCK_FACT = "Block";

    @Unique
    private static final String CHUNK_FACT = "Chunk";

    @Unique
    private static final String UNWRAPPED_PREFIX = "Unwrapped ";

    @WrapOperation(
            method = "display",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;addFactToGroup("
                            + "Lnet/minecraft/client/gui/components/debug/DebugGroup;Ljava/lang/String;"
                            + "Ljava/util/function/Consumer;)V"))
    private void exotic_worlds$wrapPositionFacts(DebugScreenDisplayer displayer, DebugGroup group, String name,
            Consumer<DebugFact> builder, Operation<Void> original) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.getCameraEntity();
        WorldFold fold = minecraft.level == null
                ? null
                : WorldLoopAttachments.getWrappedClientBoundsFold(minecraft.level);
        if (fold == null || entity == null) {
            original.call(displayer, group, name, builder);
            return;
        }

        original.call(displayer, group, name, exotic_worlds$foldedFact(name, entity, fold, builder));
        if (CHUNK_FACT.equals(name)) {
            exotic_worlds$addUnwrappedFacts(displayer, group, entity);
        }
    }

    @Unique
    private static Consumer<DebugFact> exotic_worlds$foldedFact(String name, Entity entity, WorldFold fold,
            Consumer<DebugFact> builder) {
        BlockPos feet = entity.blockPosition();
        return switch (name) {
            case XYZ_FACT -> exotic_worlds$xyzFact(fold.fold(entity.position()));
            case BLOCK_FACT -> exotic_worlds$blockFact(fold.fold(feet));
            case CHUNK_FACT -> exotic_worlds$chunkFact(fold.fold(ChunkPos.containing(feet)), feet.getY());
            default -> builder;
        };
    }

    @Unique
    private static void exotic_worlds$addUnwrappedFacts(DebugScreenDisplayer displayer, DebugGroup group,
            Entity entity) {
        BlockPos feet = entity.blockPosition();
        ChunkPos chunk = ChunkPos.containing(feet);
        displayer.addFactToGroup(group, UNWRAPPED_PREFIX + XYZ_FACT, exotic_worlds$xyzFact(entity.position()));
        displayer.addFactToGroup(group, UNWRAPPED_PREFIX + BLOCK_FACT, exotic_worlds$blockFact(feet));
        displayer.addFactToGroup(group, UNWRAPPED_PREFIX + CHUNK_FACT, fact -> fact.value(chunk.x())
                .text(" ")
                .value(SectionPos.blockToSectionCoord(feet.getY()))
                .text(" ")
                .value(chunk.z()));
    }

    @Unique
    private static Consumer<DebugFact> exotic_worlds$xyzFact(Vec3 position) {
        return fact -> fact.formattedValue("%.3f", position.x)
                .text(" / ")
                .formattedValue("%.5f", position.y)
                .text(" / ")
                .formattedValue("%.3f", position.z);
    }

    @Unique
    private static Consumer<DebugFact> exotic_worlds$blockFact(BlockPos pos) {
        return fact -> fact.value(pos.getX()).text(" ").value(pos.getY()).text(" ").value(pos.getZ());
    }

    @Unique
    private static Consumer<DebugFact> exotic_worlds$chunkFact(ChunkPos chunk, int blockY) {
        return fact -> fact.value(chunk.x())
                .text(" ")
                .value(SectionPos.blockToSectionCoord(blockY))
                .text(" ")
                .value(chunk.z())
                .text(" [")
                .value(chunk.getRegionLocalX())
                .text(" ")
                .value(chunk.getRegionLocalZ())
                .text(" in ")
                .formattedValue("r.%d.%d.mca", chunk.getRegionX(), chunk.getRegionZ())
                .text("]");
    }
}
