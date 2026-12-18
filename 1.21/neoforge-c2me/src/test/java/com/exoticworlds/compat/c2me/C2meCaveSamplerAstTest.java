package com.exoticworlds.compat.c2me;

import com.exoticworlds.engine.noise.GenerationFoldContext;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SQUARE;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.withLiveNoise;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ishland.c2me.opts.dfc.common.ast.McToAst;
import com.ishland.c2me.opts.dfc.common.ast.misc.DelegateNode;
import com.ishland.c2me.opts.dfc.common.ast.noise.DFTWeirdScaledSamplerNode;

import net.minecraft.core.Holder;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

class C2meCaveSamplerAstTest {
    private static final double SAMPLER_INPUT = 7.0;

    private static final String RARITY_VALUE_MAPPER =
            "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler$RarityValueMapper";

    @Test
    void caveSamplerOnARouterThatWrapsNothingKeepsTheCompiledNode() {
        assertInstanceOf(DFTWeirdScaledSamplerNode.class, McToAst.toAst(caveSampler()),
                "a router that wraps nothing has no fold to keep in one place, so the sampler must stay compiled");
    }

    @Test
    void caveSamplerOnAWrappedRouterDelegatesToTheFoldedBody() {
        assertInstanceOf(DelegateNode.class,
                GenerationFoldContext.withRouterBuild(SQUARE, LevelStem.OVERWORLD, List.of(), () -> McToAst.toAst(caveSampler())),
                "a compiled sampler on a wrapped router skips the rarity fold of the vanilla body");
    }

    private static DensityFunction caveSampler() {
        try {
            Class<?> mapper = Class.forName(RARITY_VALUE_MAPPER);
            Method factory = DensityFunctions.class.getMethod("weirdScaledSampler", DensityFunction.class,
                    Holder.class, mapper);
            Object type1 = mapper.getEnumConstants()[0];
            return withLiveNoise((DensityFunction) factory.invoke(null, DensityFunctions.constant(SAMPLER_INPUT),
                    NOISE_DATA, type1));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
