package com.exoticworlds.engine.mechanics;

import java.util.List;

public interface SeamPassages {
    List<SeamPassage> getAll();

    String describe();

    String describeBroken(List<SeamPassage> broken);
}
