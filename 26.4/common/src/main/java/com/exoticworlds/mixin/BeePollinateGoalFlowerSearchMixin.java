package com.exoticworlds.mixin;

import java.util.function.BiPredicate;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$BeePollinateGoal")
public class BeePollinateGoalFlowerSearchMixin {
    @Shadow(aliases = "this$0")
    @Final
    private Bee bee;

    @ModifyArg(
            method = "findNearbyFlower",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/blockscan/OrderedBlockMatcher;findFirst"
                            + "(Ljava/util/function/BiPredicate;)Ljava/util/Optional;"),
            index = 0)
    private BiPredicate<BlockPos, BlockState> exotic_worlds$flowerCandidatesThroughSeam(
            BiPredicate<BlockPos, BlockState> byRawPos) {
        WorldFold fold = ((FoldSource) this.bee).exotic_worlds$getWrappedFold();
        if (fold == null) {
            return byRawPos;
        }

        Vec3 scanOrigin = Vec3.atCenterOf(this.bee.blockPosition());
        return (pos, state) -> byRawPos.test(fold.foldFrom(scanOrigin, pos), state);
    }
}
