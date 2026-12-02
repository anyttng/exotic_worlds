package com.exoticworlds.shape.feature.floatingcrumbs;

import java.util.Arrays;
import java.util.BitSet;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.feature.ChunkWriteListener;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;

public final class TerrainMask implements ChunkWriteListener {
    private static final String MIN_Y_KEY = "min_y";

    private static final String CELLS_KEY = "cells";

    private static final String SOLID_KEY = "solid";

    private static final String WRITTEN_KEY = "written";

    private static final String LOWEST_Y_KEY = "lowest_y";

    private static final String HIGHEST_Y_KEY = "highest_y";

    private static final String BORDER_KEY = "border";

    private static final int NO_VALUE = Integer.MIN_VALUE;

    private final ChunkPos pos;

    private final int minY;

    private final CellGrid grid;

    private final BitSet solid;

    private final int lowestY;

    private final int highestY;

    private final @Nullable WorldFold turning;

    private final int @Nullable [] borderCells;

    private @Nullable BitSet written;

    private TerrainMask(ChunkPos pos, int minY, CellGrid grid, BitSet solid, int lowestY, int highestY,
            @Nullable WorldFold turning, int @Nullable [] borderCells) {
        this.pos = pos;
        this.minY = minY;
        this.grid = grid;
        this.solid = solid;
        this.lowestY = lowestY;
        this.highestY = highestY;
        this.turning = turning;
        this.borderCells = borderCells;
    }

    static TerrainMask of(boolean[] solid, ChunkPos pos, int minY, CellGrid grid, @Nullable WorldFold turning,
            int @Nullable [] borderCells) {
        BitSet bits = new BitSet(grid.getCellCount());
        int lowestY = Integer.MAX_VALUE;
        int highestY = Integer.MIN_VALUE;

        for (int cell = 0; cell < solid.length; cell++) {
            if (!solid[cell]) {
                continue;
            }

            bits.set(cell);
            int y = minY + grid.layer(cell);
            lowestY = Math.min(lowestY, y);
            highestY = Math.max(highestY, y);
        }

        return new TerrainMask(pos, minY, grid, bits, lowestY, highestY, turning, sortedCopy(borderCells));
    }

    private static int @Nullable [] loadBorder(CompoundTag tag, CellGrid grid) {
        if (!tag.contains(BORDER_KEY, Tag.TAG_INT_ARRAY)) {
            return null;
        }

        int[] cells = tag.getIntArray(BORDER_KEY);
        for (int cell : cells) {
            if (cell < 0 || cell >= grid.getCellCount()) {
                return null;
            }
        }

        return cells;
    }

    private static int @Nullable [] sortedCopy(int @Nullable [] cells) {
        if (cells == null) {
            return null;
        }

        int[] sorted = cells.clone();
        Arrays.sort(sorted);
        return sorted;
    }

    static @Nullable TerrainMask load(CompoundTag tag, ChunkPos pos, int minY, int heightBlocks,
            @Nullable WorldFold turning) {
        CellGrid grid = new CellGrid(CoordinateConstants.CHUNK_WIDTH_BLOCKS, heightBlocks);
        if (!tag.contains(SOLID_KEY, Tag.TAG_LONG_ARRAY) || intOr(tag, MIN_Y_KEY, NO_VALUE) != minY
                || intOr(tag, CELLS_KEY, NO_VALUE) != grid.getCellCount()) {
            return null;
        }

        TerrainMask mask = new TerrainMask(pos, minY, grid, BitSet.valueOf(tag.getLongArray(SOLID_KEY)),
                intOr(tag, LOWEST_Y_KEY, Integer.MAX_VALUE), intOr(tag, HIGHEST_Y_KEY, Integer.MIN_VALUE), turning,
                sortedCopy(loadBorder(tag, grid)));
        if (tag.contains(WRITTEN_KEY, Tag.TAG_LONG_ARRAY)) {
            mask.written = BitSet.valueOf(tag.getLongArray(WRITTEN_KEY));
        }

        return mask;
    }

    private static int intOr(CompoundTag tag, String key, int fallback) {
        return tag.contains(key, Tag.TAG_INT) ? tag.getInt(key) : fallback;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(MIN_Y_KEY, this.minY);
        tag.putInt(CELLS_KEY, this.grid.getCellCount());
        tag.putLongArray(SOLID_KEY, this.solid.toLongArray());
        tag.putInt(LOWEST_Y_KEY, this.lowestY);
        tag.putInt(HIGHEST_Y_KEY, this.highestY);
        int[] border = this.borderCells;
        if (border != null) {
            tag.putIntArray(BORDER_KEY, border);
        }

        BitSet overwritten = this.written;
        if (overwritten != null) {
            tag.putLongArray(WRITTEN_KEY, overwritten.toLongArray());
        }

        return tag;
    }

    @Override
    public void beforeBlockWrite(BlockPos pos) {
        int cell = this.cellOf(pos.getX() & (CoordinateConstants.CHUNK_WIDTH_BLOCKS - 1), pos.getY(),
                pos.getZ() & (CoordinateConstants.CHUNK_WIDTH_BLOCKS - 1));
        if (cell == CellGrid.NO_CELL) {
            return;
        }

        if (this.written == null) {
            this.written = new BitSet(this.grid.getCellCount());
        }

        this.written.set(cell);
    }

    ChunkPos getPos() {
        return this.pos;
    }

    boolean isEmpty() {
        return this.lowestY > this.highestY;
    }

    int getLowestY() {
        return this.lowestY;
    }

    int getHighestY() {
        return this.highestY;
    }

    int getMinY() {
        return this.minY;
    }

    CellGrid getGrid() {
        return this.grid;
    }

    int @Nullable [] getBorderCells() {
        return this.borderCells;
    }

    boolean isSolidAt(int localX, int y, int localZ) {
        int cell = this.cellOf(localX, y, localZ);
        return cell != CellGrid.NO_CELL && this.solid.get(cell);
    }

    boolean isSolidAt(FoldOrientation frame, int localX, int y, int localZ) {
        return this.isSolidAt(frame.applyToLocalX(localX, localZ, CoordinateConstants.CHUNK_WIDTH_BLOCKS), y,
                frame.applyToLocalZ(localX, localZ, CoordinateConstants.CHUNK_WIDTH_BLOCKS));
    }

    FoldOrientation @Nullable [] windowFrames(int windowChunks) {
        WorldFold fold = this.turning;
        if (fold == null) {
            return null;
        }

        int reachChunks = windowChunks / 2;
        FoldOrientation[] frames = new FoldOrientation[windowChunks * windowChunks];
        for (int stepZ = -reachChunks; stepZ <= reachChunks; stepZ++) {
            for (int stepX = -reachChunks; stepX <= reachChunks; stepX++) {
                ChunkPos slot = new ChunkPos(this.pos.x + stepX, this.pos.z + stepZ);
                frames[(stepZ + reachChunks) * windowChunks + stepX + reachChunks] = fold.foldOriented(slot).orientation();
            }
        }

        return frames;
    }

    boolean isUntouchedAt(int localX, int y, int localZ) {
        int cell = this.cellOf(localX, y, localZ);
        if (cell == CellGrid.NO_CELL || !this.solid.get(cell)) {
            return false;
        }

        BitSet overwritten = this.written;
        return overwritten == null || !overwritten.get(cell);
    }

    int cellOf(int localX, int y, int localZ) {
        int layer = y - this.minY;
        if (layer < 0 || layer >= this.grid.getLayerCount()) {
            return CellGrid.NO_CELL;
        }

        return this.grid.cell(localX, layer, localZ);
    }
}
