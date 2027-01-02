package com.exoticworlds.core.fold.transform;

public final class SeamBoxes {
    private SeamBoxes() {}

    public static double center(double min, double max) {
        return (min + max) / 2.0;
    }
}
