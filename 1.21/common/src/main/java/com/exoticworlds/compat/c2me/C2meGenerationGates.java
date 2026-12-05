package com.exoticworlds.compat.c2me;

import java.util.List;

import com.exoticworlds.compat.gate.ModPresence;

final class C2meGenerationGates {
    static final List<ModPresence> GATES = List.of(C2meOctaveNoise.GATE, C2meDfc.GATE, C2meFastNoise.GATE);

    static boolean isCoveringMixin(String mixin) {
        return mixin.equals(C2meOctaveNoise.MIXIN) || C2meDfc.MIXINS.contains(mixin)
                || C2meFastNoise.MIXINS.contains(mixin);
    }

    static boolean isScanningClass(String name) {
        return name.equals(C2meOctaveNoise.class.getSimpleName()) || C2meDfc.CLASSES.contains(name)
                || C2meFastNoise.CLASSES.contains(name);
    }

    private C2meGenerationGates() {
    }
}
