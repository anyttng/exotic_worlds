package com.exoticworlds.core.feature.noise;

import com.exoticworlds.core.feature.GenerationFeature;

public interface RandomStateFeature extends GenerationFeature {
    void atRandomState(RandomStateMoment moment);
}
