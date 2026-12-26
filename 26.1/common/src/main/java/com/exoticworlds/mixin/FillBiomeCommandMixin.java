package com.exoticworlds.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.apache.commons.lang3.mutable.MutableInt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.RegionBiomeFill;
import com.exoticworlds.engine.seam.SeamCommandErrors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;

import net.minecraft.core.Holder;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

@Mixin(FillBiomeCommand.class)
public class FillBiomeCommandMixin {
    @Unique
    private static final String exotic_worlds$FILL =
            "fill(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Holder;Ljava/util/function/Predicate;Ljava/util/function/Consumer;)Lcom/mojang/datafixers/util/Either;";
    @Inject(
            method = exotic_worlds$FILL,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;getXSpan()I",
                    ordinal = 0),
            cancellable = true)
    private static void exotic_worlds$refuseRegionAcrossSeam(
            CallbackInfoReturnable<Either<Integer, CommandSyntaxException>> cir,
            @Local(argsOnly = true) ServerLevel level,
            @Local BoundingBox region) {
        CommandSyntaxException refusal = SeamCommandErrors.refusalForAmbiguousRegion(
                WorldLoopAttachments.getWrappedFold(level), region);
        if (refusal == null) {
            return;
        }

        cir.setReturnValue(Either.right(refusal));
    }

    @WrapOperation(
            method = exotic_worlds$FILL,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/commands/FillBiomeCommand;makeResolver(Lorg/apache/commons/lang3/mutable/MutableInt;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/core/Holder;Ljava/util/function/Predicate;)Lnet/minecraft/world/level/biome/BiomeResolver;"))
    private static BiomeResolver exotic_worlds$resolveOnTheRegionsPieces(MutableInt count, ChunkAccess chunk,
            BoundingBox region, Holder<Biome> toFill, Predicate<Holder<Biome>> filter,
            Operation<BiomeResolver> original, @Local(argsOnly = true) ServerLevel level) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        List<BoundingBox> pieces = fold == null ? List.of() : RegionBiomeFill.piecesOn(fold, region, chunk.getPos());
        if (pieces.isEmpty()) {
            return original.call(count, chunk, region, toFill, filter);
        }

        List<BiomeResolver> resolvers = new ArrayList<>(pieces.size());
        for (BoundingBox piece : pieces) {
            resolvers.add(original.call(count, chunk, piece, toFill, filter));
        }

        return exotic_worlds$joined(pieces, resolvers);
    }

    @Unique
    private static BiomeResolver exotic_worlds$joined(List<BoundingBox> pieces, List<BiomeResolver> resolvers) {
        if (resolvers.size() == 1) {
            return resolvers.getFirst();
        }

        return (quartX, quartY, quartZ, sampler) -> resolvers
                .get(RegionBiomeFill.pieceIndexAt(pieces, quartX, quartY, quartZ))
                .getNoiseBiome(quartX, quartY, quartZ, sampler);
    }
}
