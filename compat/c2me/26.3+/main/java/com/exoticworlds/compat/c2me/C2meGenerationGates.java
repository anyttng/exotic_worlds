package com.exoticworlds.compat.c2me;

import java.util.List;

import com.exoticworlds.compat.gate.ModPresence;

final class C2meGenerationGates {
    static final List<ModPresence> GATES = List.of();

    static boolean isCoveringMixin(String mixin) {
        return false;
    }

    static boolean isScanningClass(String name) {
        return false;
    }

    private C2meGenerationGates() {
    }
}
