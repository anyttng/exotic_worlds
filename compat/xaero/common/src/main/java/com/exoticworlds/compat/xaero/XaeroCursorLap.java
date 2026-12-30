package com.exoticworlds.compat.xaero;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

import xaero.map.gui.MapTileSelection;

public final class XaeroCursorLap {
    private int cursorLapX;
    private int cursorLapZ;
    private int selectionLapX;
    private int selectionLapZ;
    private @Nullable Object trackedSelection;
    private int selectionEndX;
    private int selectionEndZ;
    private boolean isSelectionEndPending;
    private ChunkPos selectionEnd = ChunkPos.ZERO;

    public BlockPos foldCursor(int rawX, int rawZ) {
        return foldCursor(XaeroWorldMapFold.getBrowsedFold(), rawX, rawZ);
    }

    BlockPos foldCursor(@Nullable WorldFold fold, int rawX, int rawZ) {
        BlockPos folded = XaeroWorldMapFold.foldBlock(fold, rawX, rawZ);
        this.cursorLapX = rawX - folded.getX();
        this.cursorLapZ = rawZ - folded.getZ();
        return folded;
    }

    public int seatX(int x) {
        return x + this.cursorLapX;
    }

    public int seatZ(int z) {
        return z + this.cursorLapZ;
    }

    public ChunkPos selectionEnd(MapTileSelection selection, int cursorX, int cursorZ) {
        return selectionEnd(XaeroWorldMapFold.getBrowsedFold(), selection, selection.getStartX(), selection.getStartZ(),
                cursorX, cursorZ);
    }

    ChunkPos selectionEnd(@Nullable WorldFold fold, Object selection, int startX, int startZ, int cursorX,
            int cursorZ) {
        if (this.isSelectionEndPending) {
            this.isSelectionEndPending = false;
            return this.selectionEnd;
        }

        int endX = SectionPos.blockToSectionCoord(cursorX);
        int endZ = SectionPos.blockToSectionCoord(cursorZ);
        boolean isFresh = selection != this.trackedSelection;
        this.trackedSelection = selection;
        ChunkPos reference = isFresh ? new ChunkPos(startX, startZ) : new ChunkPos(this.selectionEndX, this.selectionEndZ);
        ChunkPos unwrapped = XaeroWorldMapFold.nearestChunk(fold, reference, endX, endZ);
        this.selectionEndX = ChunkPositions.getX(unwrapped);
        this.selectionEndZ = ChunkPositions.getZ(unwrapped);
        this.selectionLapX = this.cursorLapX - SectionPos.sectionToBlockCoord(ChunkPositions.getX(unwrapped) - endX);
        this.selectionLapZ = this.cursorLapZ - SectionPos.sectionToBlockCoord(ChunkPositions.getZ(unwrapped) - endZ);
        this.selectionEnd = new ChunkPos(
                AxisCopies.ofChunks(fold, Direction.Axis.X).withinOneLap(startX, ChunkPositions.getX(unwrapped)),
                AxisCopies.ofChunks(fold, Direction.Axis.Z).withinOneLap(startZ, ChunkPositions.getZ(unwrapped)));
        this.isSelectionEndPending = true;
        return this.selectionEnd;
    }

    public int seatSelectionX(int chunkX) {
        return chunkX + SectionPos.blockToSectionCoord(this.selectionLapX);
    }

    public int seatSelectionZ(int chunkZ) {
        return chunkZ + SectionPos.blockToSectionCoord(this.selectionLapZ);
    }
}
