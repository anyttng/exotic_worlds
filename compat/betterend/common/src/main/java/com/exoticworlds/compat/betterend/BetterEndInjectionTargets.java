package com.exoticworlds.compat.betterend;

public final class BetterEndInjectionTargets {
    public static final String NOISE_EVAL_2D = "Lorg/betterx/betterend/noise/OpenSimplexNoise;eval(DD)D";

    public static final String NOISE_EVAL_3D = "Lorg/betterx/betterend/noise/OpenSimplexNoise;eval(DDD)D";

    public static final String EXPRESSION = "MIXINEXTRAS:EXPRESSION";

    public static final String NOISE_EVAL = "eval";

    public static final String X_SCALE_2D = "?.eval(? * @(?), ?)";

    public static final String Z_SCALE_2D = "?.eval(?, ? * @(?))";

    public static final String X_SCALE_3D = "?.eval(? * @(?), ?, ?)";

    public static final String Z_SCALE_3D = "?.eval(?, ?, ? * @(?))";

    public static final String X_SCALE = "xScale";

    public static final String Z_SCALE = "zScale";

    private BetterEndInjectionTargets() {
    }
}
