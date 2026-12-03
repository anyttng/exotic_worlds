package com.exoticworlds.compat.journeymap;

import java.util.List;

public interface JourneyMapSeams {
    int SEAM_ARGB = 0x59FFFFFF;

    List<Rect> exotic_worlds$seamRects(double offsetXPixels, double offsetZPixels);

    record Rect(int minXPixels, int minYPixels, int maxXPixels, int maxYPixels) {
    }
}
