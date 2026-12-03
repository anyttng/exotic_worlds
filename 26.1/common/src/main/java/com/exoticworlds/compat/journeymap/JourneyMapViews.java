package com.exoticworlds.compat.journeymap;

import journeymap.api.v2.client.display.Context;

public final class JourneyMapViews {
    private JourneyMapViews() {
    }

    public static JourneyMapView toView(Context.UI ui) {
        return switch (ui) {
            case Fullscreen -> JourneyMapView.FULLSCREEN;
            case Minimap -> JourneyMapView.MINIMAP;
            case Webmap -> JourneyMapView.WEBMAP;
        };
    }
}
