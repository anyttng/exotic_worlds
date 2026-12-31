package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.SlotAxis;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

public final class SlotDomains {
    private static final WrapDomain UNWRAPPED = new WrapDomain.Noop();

    public static WrapDomain getDomain(TranslationLattice lattice, SlotAxis axis) {
        return switch (axis) {
            case X -> lattice.getX();
            case Z -> lattice.getZ();
            case NONE -> UNWRAPPED;
        };
    }

    private SlotDomains() {
    }
}
