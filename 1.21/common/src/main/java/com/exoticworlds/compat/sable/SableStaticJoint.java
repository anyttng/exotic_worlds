package com.exoticworlds.compat.sable;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.transform.DeckTransformation;

public interface SableStaticJoint {
    @Nullable SableStaticAnchor exotic_worlds$staticAnchor();

    void exotic_worlds$anchorToWorld(SableStaticAnchor anchor, SableConstraintGraph graph);

    void exotic_worlds$followLap(DeckTransformation lap);

    void exotic_worlds$resendMotors();
}
