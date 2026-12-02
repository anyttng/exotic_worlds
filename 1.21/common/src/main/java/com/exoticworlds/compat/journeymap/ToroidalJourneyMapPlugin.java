package com.exoticworlds.compat.journeymap;

import org.slf4j.Logger;

import com.uber.nullaway.annotations.Initializer;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.fold.WorldFold;
import com.mojang.logging.LogUtils;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.client.display.DisplayType;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.event.MappingEvent;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ClientEventRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

@JourneyMapPlugin(apiVersion = "2.0.0", dependencies = {}, require = false)
public class ToroidalJourneyMapPlugin implements IClientPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();

    private IClientAPI api;

    @Override
    public String getModId() {
        return ExoticWorlds.MODID;
    }

    @Override
    @Initializer
    public void initialize(IClientAPI api) {
        this.api = api;
        ClientEventRegistry.MAPPING_EVENT.subscribe(ExoticWorlds.MODID, this::onMapping);
        LOGGER.info("[ew/jm-compat] plugin initialized jm_api={}", api.getClass().getName());
    }

    private void onMapping(MappingEvent event) {
        if (event.getStage() == MappingEvent.Stage.MAPPING_STOPPED) {
            this.api.removeAll(ExoticWorlds.MODID);
            return;
        }

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().equals(event.dimension)) {
            return;
        }

        WorldFold fold = ClientFolds.of(level);
        if (fold == null || !this.api.playerAccepts(ExoticWorlds.MODID, DisplayType.Polygon)) {
            return;
        }

        for (PolygonOverlay overlay : SeamOverlays.build(event.dimension, fold)) {
            try {
                this.api.show(overlay);
            } catch (Exception e) {
                LOGGER.warn("[ew/jm-compat] seam_overlay show failed", e);
            }
        }
    }
}
