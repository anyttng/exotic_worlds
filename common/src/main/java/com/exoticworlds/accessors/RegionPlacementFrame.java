package com.exoticworlds.accessors;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.engine.gen.RegionReach;

public interface RegionPlacementFrame {
    RegionReach exotic_worlds$enterPlacementFrame(DeckTransformation placementToRegion);

    void exotic_worlds$exitPlacementFrame(RegionReach found);
}
