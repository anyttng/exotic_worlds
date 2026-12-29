package com.exoticworlds.shape.flat.noise;

import java.util.Optional;

import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.engine.mechanics.NoiseScaleSpan;
import com.exoticworlds.engine.noise.periodic.LapFloor;

public record LapScaleSpan(int rungBlocks) implements NoiseScaleSpan {
    private static final long FLOOR_CELLS = LapFloor.TWO_CELLS.period;

    public static Optional<NoiseScaleSpan> of(PeriodicFold fold) {
        int lap = LapCompression.lapBlocks(fold);
        return lap == LapCompression.UNBOUNDED_LAP ? Optional.empty() : Optional.of(new LapScaleSpan(lap));
    }

    @Override
    public long rungCells(double layerScale) {
        return Math.max(FLOOR_CELLS, Math.round(this.rungBlocks * layerScale));
    }

    @Override
    public Object latticeCells(double layerScale) {
        return rungCells(layerScale);
    }
}
