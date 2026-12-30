package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.ChunkFrame;
import com.exoticworlds.engine.fold.ChunkSeat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;

// Below the default 1000, or another mod's INVOKE injector into the overwritten getBlockState is refused at load.
@Mixin(value = ProtoChunk.class, priority = 900)
public class ProtoChunkReadMixin {
    @Overwrite
    public BlockState getBlockState(BlockPos pos) {
        ProtoChunk chunk = (ProtoChunk) (Object) this;
        ChunkPos own = chunk.getPos();
        if (ChunkSeat.isSittingIn(own, pos.getX(), pos.getZ())) {
            return exotic_worlds$readStoredState(chunk, pos);
        }

        WorldFold fold = WorldLoopAttachments.getFoldIfLevel(
                ((ChunkAccessAccessor) this).exotic_worlds$getLevelHeightAccessor());
        WorldFold.Folded<BlockPos> seated = ChunkFrame.seat(fold, own, pos);
        return seated == null
                ? exotic_worlds$readStoredState(chunk, pos)
                : ChunkFrame.toReader(exotic_worlds$readStoredState(chunk, seated.value()), seated.orientation());
    }

    @Unique
    private static BlockState exotic_worlds$readStoredState(ProtoChunk chunk, BlockPos pos) {
        int y = pos.getY();
        if (chunk.isOutsideBuildHeight(y)) {
            return Blocks.VOID_AIR.defaultBlockState();
        }

        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
        return section.hasOnlyAir()
                ? Blocks.AIR.defaultBlockState()
                : section.getBlockState(pos.getX() & 15, y & 15, pos.getZ() & 15);
    }
}
