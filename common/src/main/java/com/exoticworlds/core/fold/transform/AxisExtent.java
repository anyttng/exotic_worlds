package com.exoticworlds.core.fold.transform;

public record AxisExtent(int minBlock, int maxBlock) {
    public boolean isOutside(double coord) {
        return coord < this.minBlock || coord >= (double) this.maxBlock + 1;
    }
}
