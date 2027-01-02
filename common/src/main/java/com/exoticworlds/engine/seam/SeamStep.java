package com.exoticworlds.engine.seam;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;

import net.minecraft.world.phys.Vec3;

public record SeamStep(Vec3 from, Vec3 to) {
    private static final double SLACK_BLOCKS = 0.01;

    public DeckTransformation foldTransformation(WorldFold fold, Vec3 position) {
        DeckTransformation along = isWithinReach(position) ? fold.foldTransformationAlong(this.from, position) : null;
        return along == null ? fold.foldTransformation(position) : along;
    }

    private boolean isWithinReach(Vec3 position) {
        return position.subtract(this.from).horizontalDistance()
                <= this.to.subtract(this.from).horizontalDistance() + SLACK_BLOCKS;
    }
}
