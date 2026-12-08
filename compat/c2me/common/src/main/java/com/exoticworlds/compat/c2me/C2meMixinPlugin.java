package com.exoticworlds.compat.c2me;

import java.util.List;
import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Mixins;

import com.bawnorton.mixinsquared.MixinSquaredBootstrap;
import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;

public class C2meMixinPlugin extends ModPresenceGatePlugin {
    static final String CONFIG = "exotic_worlds.compat.c2me.mixins.json";
    static final String C2ME_PACKAGE = "com/ishland/c2me/";
    static final String FLOWSCHED_PACKAGE = "com/ishland/flowsched/";

    static final ModPresence AQUIFER_GATE = ModPresence.gate(LogUtils.getLogger(),
                    "[ew/c2me-compat] gate aquifer_handler_present")
            .probing("com/ishland/c2me/opts/worldgen/vanilla/mixin/aquifer/MixinAquiferSamplerImpl.class")
            .checking(CONFIG, C2meAquifer.MIXIN::equals)
            .modPackages(C2ME_PACKAGE, FLOWSCHED_PACKAGE)
            .scanning(C2meAquifer.class.getSimpleName()::equals)
            .build();

    public C2meMixinPlugin() {
        super(Stream.of(List.of(C2meChunkSystem.GATE, C2meLightingLock.GATE, C2meNoTickVd.GATE),
                C2meGenerationGates.GATES, List.of(AQUIFER_GATE, C2meNativeNoise.GATE)).flatMap(List::stream)
                .toArray(ModPresence[]::new));
    }

    @Override
    public void onLoad(String mixinPackage) {
        MixinSquaredBootstrap.init();
        Mixins.registerErrorHandlerClass(C2meMixinErrorHandler.class.getName());
        super.onLoad(mixinPackage);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (AQUIFER_GATE.isCovering(mixinClassName)) {
            return C2meAquifer.isAquiferOptimized();
        }

        if (C2meNativeNoise.GATE.isCovering(mixinClassName)) {
            return C2meNativeNoise.isOverwritingNoise() && C2meNativeNoise.GATE.isAdmitting(mixinClassName);
        }

        return super.shouldApplyMixin(targetClassName, mixinClassName);
    }
}
