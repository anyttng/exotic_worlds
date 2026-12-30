package com.exoticworlds.engine.seam;

public interface SpreadArea {
    record Bounds(double minX, double minZ, double maxX, double maxZ) {
        public double xSpanBlocks() {
            return this.maxX - this.minX;
        }

        public double zSpanBlocks() {
            return this.maxZ - this.minZ;
        }
    }

    record Confined(double x, double z, boolean isClamped) {
    }

    Bounds getRandomBounds();

    Confined confine(double x, double z);
}
