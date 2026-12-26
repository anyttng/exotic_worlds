package com.exoticworlds.compat.sable;

import java.util.Optional;

import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignFrameSource;
import com.exoticworlds.core.ForeignSpan;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class SableFrames implements ForeignFrameSource {
    @Override
    public Optional<ForeignFrame> frameOf(Level level) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return Optional.empty();
        }

        Vector2i origin = container.getOrigin();
        return Optional.of(plotGrid(origin.x, origin.y, container.getLogSideLength(), container.getLogPlotSize()));
    }

    @Override
    public Optional<ForeignFrame> getFrameBeforeLevel() {
        return Optional.of(plotGrid(SubLevelContainer.DEFAULT_ORIGIN, SubLevelContainer.DEFAULT_ORIGIN,
                SubLevelContainer.DEFAULT_LOG_SIZE_LENGTH, SubLevelContainer.DEFAULT_LOG_PLOT_SIZE));
    }

    @Override
    public Vec3 seatInWorld(@Nullable Level level, Vec3 stored) {
        return Sable.HELPER.projectOutOfSubLevel(level, stored);
    }

    private static ForeignFrame plotGrid(int originPlotX, int originPlotZ, int logPlotsPerSide, int logPlotSize) {
        int plotsPerSide = 1 << logPlotsPerSide;
        return new ForeignFrame(
                plotChunks(originPlotX, plotsPerSide, logPlotSize),
                plotChunks(originPlotZ, plotsPerSide, logPlotSize));
    }

    static ForeignSpan plotChunks(int originPlot, int plotsPerSide, int logPlotSize) {
        return new ForeignSpan(originPlot << logPlotSize, (originPlot + plotsPerSide) << logPlotSize);
    }
}
