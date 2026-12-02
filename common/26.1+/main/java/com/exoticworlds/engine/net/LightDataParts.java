package com.exoticworlds.engine.net;

import java.util.BitSet;
import java.util.List;

record LightDataParts(BitSet skyYMask, BitSet blockYMask, BitSet emptySkyYMask, BitSet emptyBlockYMask,
        List<byte[]> skyUpdates, List<byte[]> blockUpdates) {
    LightDataParts withUpdates(List<byte[]> turnedSkyUpdates, List<byte[]> turnedBlockUpdates) {
        return new LightDataParts(skyYMask, blockYMask, emptySkyYMask, emptyBlockYMask, turnedSkyUpdates,
                turnedBlockUpdates);
    }
}
