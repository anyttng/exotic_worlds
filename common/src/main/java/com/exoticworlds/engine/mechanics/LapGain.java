package com.exoticworlds.engine.mechanics;

public record LapGain(String lap, int lapBlocks, double blocks, boolean isAtZero) {
    public static LapGain of(String lap, int lapBlocks, double blocks) {
        return new LapGain(lap, lapBlocks, blocks, false);
    }

    public static LapGain atZero(String lap) {
        return new LapGain(lap, 0, 0.0, true);
    }
}
