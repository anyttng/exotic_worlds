package com.exoticworlds.shape.cuboid.stretch.client;

import java.io.IOException;

import com.exoticworlds.ExoticWorlds;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

@EventBusSubscriber(modid = ExoticWorlds.MODID, value = Dist.CLIENT)
public final class CuboidShaderRegistration {
    @SubscribeEvent
    static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        StretchShaders.registerAll((id, onLoaded) -> event.registerShader(
                new ShaderInstance(event.getResourceProvider(), id, DefaultVertexFormat.BLOCK), onLoaded));
    }

    private CuboidShaderRegistration() {
    }
}
