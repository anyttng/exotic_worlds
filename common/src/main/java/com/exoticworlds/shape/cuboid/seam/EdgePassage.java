package com.exoticworlds.shape.cuboid.seam;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.fold.FoldedQuart;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPoint;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

public record EdgePassage(WorldFold fold, CuboidAtlas atlas, CuboidEdge edge, CuboidFace first) implements SeamPassage {
    private static final String BROKEN_EDGE_KEY = "commands.exotic_worlds.check_edge.broken.edge";
    private static final String FACE_KEY_PREFIX = "commands.exotic_worlds.check_edge.face.";
    private static final String FACE_SEPARATOR = "-";
    private static final int SAMPLES_PER_EDGE = 3;
    private static final int PAST_THE_EDGE = QuartPos.toBlock(1);
    private static final int SAMPLE_Y = 64;

    @Override
    public List<SeamPoint> samples() {
        List<SeamPoint> samples = new ArrayList<>();
        for (int sample = 1; sample <= SAMPLES_PER_EDGE; sample++) {
            samples.add(pointAt(lengthBlocks() * sample / (SAMPLES_PER_EDGE + 1)));
        }

        return samples;
    }

    public int lengthBlocks() {
        return switch (this.edge.firstSide()) {
            case WEST, EAST -> this.first.depthBlocks();
            default -> this.first.widthBlocks();
        };
    }

    public SeamPoint pointAt(int alongBlocks) {
        int endX = this.first.minBlockX() + this.first.widthBlocks();
        int endZ = this.first.minBlockZ() + this.first.depthBlocks();
        int alongX = this.first.minBlockX() + alongBlocks;
        int alongZ = this.first.minBlockZ() + alongBlocks;
        return switch (this.edge.firstSide()) {
            case WEST -> new SeamPoint(this.first.minBlockX() - PAST_THE_EDGE, SAMPLE_Y, alongZ);
            case EAST -> new SeamPoint(endX + PAST_THE_EDGE, SAMPLE_Y, alongZ);
            case NORTH -> new SeamPoint(alongX, SAMPLE_Y, this.first.minBlockZ() - PAST_THE_EDGE);
            case SOUTH -> new SeamPoint(alongX, SAMPLE_Y, endZ + PAST_THE_EDGE);
            default -> throw new IllegalArgumentException("A face has no " + this.edge.firstSide() + " edge");
        };
    }

    @Override
    public SeamPoint away(SeamPoint point) {
        return new SeamPoint(
                Mth.floor(this.edge.transform().applyX(point.x(), point.z())),
                point.y(),
                Mth.floor(this.edge.transform().applyZ(point.x(), point.z())));
    }

    @Override
    public SeamPoint awayQuart(SeamPoint quart) {
        long folded = FoldedQuart.fold(this.fold, quart.x(), quart.y(), quart.z());
        return new SeamPoint(FoldedQuart.x(folded), quart.y(), FoldedQuart.z(folded));
    }

    @Override
    public <T> T reading(SeamPoint at, Supplier<T> read) {
        try (GenerationFoldContext.Context.FoldScope scope =
                GenerationFoldContext.getContext().withFold(this.fold, askingChunk(at))) {
            return read.get();
        }
    }

    @Override
    public boolean hasChunkTwin() {
        return false;
    }

    @Override
    public MutableComponent describeBreak(String dimension, String field) {
        return Component.translatable(BROKEN_EDGE_KEY, dimension, field, faceName(this.edge.first()),
                faceName(this.edge.second()));
    }

    private static Component faceName(CuboidFace.Side side) {
        return Component.translatable(FACE_KEY_PREFIX + side.name().toLowerCase(Locale.ROOT));
    }

    String getFaceNames() {
        return this.edge.first() + FACE_SEPARATOR + this.edge.second();
    }

    private ChunkPos askingChunk(SeamPoint at) {
        if (this.atlas.faceAt(at.x(), at.z()) != null) {
            return ChunkPositions.containing(new BlockPos(at.x(), at.y(), at.z()));
        }

        int endX = this.first.minBlockX() + this.first.widthBlocks();
        int endZ = this.first.minBlockZ() + this.first.depthBlocks();
        return ChunkPositions.containing(new BlockPos(
                Math.clamp(at.x(), this.first.minBlockX(), endX - 1),
                at.y(),
                Math.clamp(at.z(), this.first.minBlockZ(), endZ - 1)));
    }
}
