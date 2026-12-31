package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.shape.flat.fold.PeriodicFold;

public enum LapFloor {
    FOUR_CELLS(4L),
    TWO_CELLS(2L),
    HELD(PeriodicNoiseSampler.HELD_PERIOD);

    public final long period;

    LapFloor(long period) {
        this.period = period;
    }

    public static LapFloor of(PeriodicFold fold) {
        return fold.getBlockLattice().areBothLooped() ? TWO_CELLS : HELD;
    }
}
