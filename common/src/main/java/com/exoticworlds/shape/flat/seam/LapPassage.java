package com.exoticworlds.shape.flat.seam;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;

import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public record LapPassage(Direction.Axis axis, int shiftX, int shiftZ) implements SeamPassage {
    private static final String BROKEN_KEY = "commands.exotic_worlds.check_edge.broken";

    private static final int[] SAMPLE_X = {0, 100, 255};
    private static final int[] SAMPLE_Z = {0, 137, -211};
    private static final int SAMPLE_Y = 64;

    private static final List<SeamPoint> SAMPLES = samplesOf();

    private static List<SeamPoint> samplesOf() {
        List<SeamPoint> samples = new ArrayList<>();
        for (int z : SAMPLE_Z) {
            for (int x : SAMPLE_X) {
                samples.add(new SeamPoint(x, SAMPLE_Y, z));
            }
        }

        return List.copyOf(samples);
    }

    @Override
    public List<SeamPoint> samples() {
        return SAMPLES;
    }

    @Override
    public SeamPoint away(SeamPoint point) {
        return new SeamPoint(point.x() + this.shiftX, point.y(), point.z() + this.shiftZ);
    }

    @Override
    public SeamPoint awayQuart(SeamPoint quart) {
        return new SeamPoint(quart.x() + QuartPos.fromBlock(this.shiftX), quart.y(),
                quart.z() + QuartPos.fromBlock(this.shiftZ));
    }

    @Override
    public <T> T reading(SeamPoint at, Supplier<T> read) {
        return read.get();
    }

    @Override
    public boolean hasChunkTwin() {
        return true;
    }

    @Override
    public MutableComponent describeBreak(String dimension, String field) {
        return Component.translatable(BROKEN_KEY, dimension, field);
    }

    int getWidthBlocks() {
        return this.axis == Direction.Axis.X ? this.shiftX : this.shiftZ;
    }
}
