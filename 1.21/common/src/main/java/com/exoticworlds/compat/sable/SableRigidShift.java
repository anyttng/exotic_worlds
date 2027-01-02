package com.exoticworlds.compat.sable;

import org.joml.Vector3d;

import com.exoticworlds.core.fold.transform.DeckTransformation;

final class SableRigidShift {
    static void requireTranslation(DeckTransformation seat) {
        if (!seat.getOrientation().isIdentity()) {
            throw new IllegalStateException("A Sable body crosses a seam by translation alone, and this seam applies "
                    + seat.getOrientation() + ": a reflection is not a rigid-body rotation");
        }
    }

    static Vector3d translationOf(DeckTransformation seat) {
        requireTranslation(seat);
        return new Vector3d(seat.blockTransform().xShift(), 0.0, seat.blockTransform().zShift());
    }

    private SableRigidShift() {
    }
}
