package com.exoticworlds.compat.betterend;

import com.exoticworlds.compat.worldgen.LapFrame;

import net.minecraft.core.BlockPos;

public record IslandLapGrid(IslandLapAxis x, IslandLapAxis z, LapFrame frame) {
    private static final double CELL_MIDDLE = 0.5;

    public double frameX(double blockX, double blockZ) {
        return this.frame.frameX(blockX, blockZ);
    }

    public double blockX(double frameX, double blockZ) {
        return this.frame.blockX(frameX, blockZ);
    }

    public boolean isSheared() {
        return this.frame.getShear() != 0.0;
    }

    public int getReachCellsX() {
        double reachBlocks = Math.min(this.x.cellBlocks(), this.z.cellBlocks()) * (1.0 + Math.abs(this.frame.getShear()));
        return (int) Math.ceil(reachBlocks / this.x.cellBlocks());
    }

    public long squaredCellsFromOrigin(int cellX, int cellZ) {
        long[] fromOrigin = cellsFromOrigin(this.x.wrap(cellX), this.z.wrap(cellZ));
        return fromOrigin[0] * fromOrigin[0] + fromOrigin[1] * fromOrigin[1];
    }

    public long[] cellsFromOrigin(int cellX, int cellZ) {
        double middleZ = middle(this.z, cellZ);
        long[] laps = this.frame.nearestOriginLaps(this.frame.blockX(middle(this.x, cellX), middleZ), middleZ,
                this.x.originLapsOfCell(cellX), this.z.originLapsOfCell(cellZ));
        return new long[] {cellX - laps[0] * this.x.cells(), cellZ - laps[1] * this.z.cells()};
    }

    public long squaredFromNearestOrigin(BlockPos canonical) {
        long[] laps = originLapsNearest(canonical.getX(), canonical.getZ());
        long x = canonical.getX() - this.frame.shiftX(laps[0], laps[1]);
        long z = canonical.getZ() - this.frame.shiftZ(laps[1]);
        return x * x + z * z;
    }

    public SeatedIslandPos seat(BlockPos canonical, int cellX, int cellZ) {
        return seated(canonical, this.x.laps(cellX), this.z.laps(cellZ));
    }

    public SeatedIslandPos seatNearOrigin(BlockPos canonical, int cellX, int cellZ) {
        double middleZ = middle(this.z, cellZ);
        long[] laps = originLapsNearest(this.frame.blockX(middle(this.x, cellX), middleZ), middleZ);
        return seated(canonical, laps[0], laps[1]);
    }

    private SeatedIslandPos seated(BlockPos canonical, long lapsX, long lapsZ) {
        return new SeatedIslandPos(Math.toIntExact(canonical.getX() + this.frame.shiftX(lapsX, lapsZ)), canonical.getY(),
                Math.toIntExact(canonical.getZ() + this.frame.shiftZ(lapsZ)), canonical);
    }

    private long[] originLapsNearest(double blockX, double blockZ) {
        return this.frame.nearestOriginLaps(blockX, blockZ, this.x.originLaps(this.frame.frameX(blockX, blockZ)),
                this.z.originLaps(blockZ));
    }

    private static double middle(IslandLapAxis axis, int cell) {
        return (cell + CELL_MIDDLE) * axis.cellBlocks();
    }
}
