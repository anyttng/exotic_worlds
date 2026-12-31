package com.exoticworlds.compat.distanthorizons;

import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.gate.ModPresence;
import com.exoticworlds.compat.gate.ModPresenceGatePlugin;

public class DhMixinPlugin extends ModPresenceGatePlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DH_PACKAGE = "com/seibel/distanthorizons/";
    private static final String CLIENT_API = "com/seibel/distanthorizons/core/api/internal/ClientApi.class";
    private static final String CONFIG = "exotic_worlds.compat.distanthorizons.mixins.json";
    private static final List<String> DH_3_4_MIXINS = List.of("ChunkHashRepoSaveAllMixin", "LodQuadTreeParentWaitMixin");
    private static final List<String> DH_3_5_MIXINS =
            List.of("DhRoughStructureGeneratorMixin", "DhRoughStructureMixin");

    private static final ModPresence DH = ModPresence.gate(LOGGER, "[ew/dh-compat] gate distanthorizons_present")
            .probing(CLIENT_API)
            .checking(CONFIG, mixin -> !DH_3_4_MIXINS.contains(mixin) && !DH_3_5_MIXINS.contains(mixin))
            .modPackages(DH_PACKAGE)
            .scanning(owned -> true)
            .build();

    private static final ModPresence DH_3_4 = ModPresence.gate(LOGGER, "[ew/dh-compat] gate distanthorizons_3_4_present")
            .probing(CLIENT_API)
            .checking(CONFIG, DH_3_4_MIXINS::contains)
            .requiring(DH)
            .modPackages(DH_PACKAGE)
            .scanning(owned -> false)
            .build();

    private static final ModPresence DH_3_5 = ModPresence.gate(LOGGER, "[ew/dh-compat] gate distanthorizons_3_5_present")
            .probing(CLIENT_API)
            .checking(CONFIG, DH_3_5_MIXINS::contains)
            .requiring(DH)
            .modPackages(DH_PACKAGE)
            .scanning(owned -> false)
            .build();

    public DhMixinPlugin() {
        super(DH, DH_3_4, DH_3_5);
    }
}
