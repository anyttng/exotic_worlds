package com.exoticworlds.shape.cuboid.stretch.client;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.joml.Vector2dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

public final class StretchShaders {
    private static final String SHADER_PREFIX = "cuboid_";
    private static final List<String> GAME_SHADERS = List.of("rendertype_solid", "rendertype_cutout_mipped",
            "rendertype_cutout", "rendertype_translucent", "rendertype_tripwire");
    private static final Map<String, ShaderInstance> STRETCHED = new HashMap<>();

    @FunctionalInterface
    public interface Registrar {
        void register(ResourceLocation id, Consumer<ShaderInstance> onLoaded) throws IOException;
    }

    public static void registerAll(Registrar registrar) throws IOException {
        for (String gameShader : GAME_SHADERS) {
            registrar.register(ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, SHADER_PREFIX + gameShader),
                    shader -> STRETCHED.put(gameShader, shader));
        }
    }

    public static void prepare() {
        CuboidStretch.prepareDraw(() -> STRETCHED.size() == GAME_SHADERS.size());
    }

    public static @Nullable ShaderInstance choose(@Nullable ShaderInstance shader) {
        StretchValues values = CuboidStretch.getValues();
        ShaderInstance stretched = shader == null ? null : STRETCHED.get(shader.getName());
        if (stretched == null || values == null) {
            return shader;
        }

        set(stretched, "CameraFromVertex", values.cameraFromVertex());
        set(stretched, "DrawnCamera", values.drawnCamera());
        set(stretched, "TowardPlayer", values.towardPlayer());
        stretched.safeGetUniform("FarWeight").set(values.farWeight());
        stretched.safeGetUniform("Turn").set(values.turn());
        return stretched;
    }

    private static void set(ShaderInstance shader, String name, Vector2dc value) {
        shader.safeGetUniform(name).set((float) value.x(), (float) value.y());
    }

    private StretchShaders() {
    }
}
