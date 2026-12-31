package com.exoticworlds.core.fold;

import java.util.List;

import com.exoticworlds.core.fold.loop.WorldLoopFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;
import com.exoticworlds.core.world.WorldLoopBounds;

public final class WorldFoldFixture {
    public static final WorldLoopBounds SQUARE = ShapeFixtures.loopedBounds(-32, 32, -32, 32);
    public static final WorldLoopBounds ODD_BOUNDS = ShapeFixtures.loopedBounds(-2, 3, -2, 3);
    public static final WorldLoopBounds UNEVEN_BOUNDS = ShapeFixtures.loopedBounds(-48, 16, 0, 16);
    public static final WorldLoopBounds UNIT_BOUNDS = ShapeFixtures.loopedBounds(0, 1, 0, 1);
    public static final WorldLoopBounds X_ONLY_BOUNDS =
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE);

    public static final PeriodicFold EVEN = new WorldLoopFold(SQUARE, ShapeOptions.DEFAULT);
    public static final PeriodicFold ODD = new WorldLoopFold(ODD_BOUNDS, ShapeOptions.DEFAULT);
    public static final PeriodicFold UNEVEN = new WorldLoopFold(UNEVEN_BOUNDS, ShapeOptions.DEFAULT);
    public static final PeriodicFold UNIT = new WorldLoopFold(UNIT_BOUNDS, ShapeOptions.DEFAULT);
    public static final PeriodicFold X_ONLY = new WorldLoopFold(X_ONLY_BOUNDS, ShapeOptions.DEFAULT);

    public static final List<PeriodicFold> PER_AXIS = List.of(EVEN, ODD, UNEVEN, X_ONLY, PeriodicFolds.NOOP);

    private WorldFoldFixture() {
    }
}
