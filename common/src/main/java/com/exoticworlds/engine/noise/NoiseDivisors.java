package com.exoticworlds.engine.noise;

public interface NoiseDivisors {
    NoiseDivisors UNDIVIDED = () -> true;

    boolean isUndivided();
}
