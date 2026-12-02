package com.exoticworlds.api.v1.client;

import com.exoticworlds.api.v1.Broken;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.bridge.v1.client.CustomizerBridge;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

/**
 * The screen behind the Customize button on the create-world screen, one per shape. A shape with no customizer
 * registered leaves the button dark; register at startup, from the client side only, beside
 * {@link com.exoticworlds.api.v1.shape.ShapeModule#register()}.
 *
 * @deprecated no screen shows a Customize button any more, so a customizer registered here is never opened. A
 *     {@link com.exoticworlds.api.v2.shape.ShapeV2} has no screen of its own: what the player tunes are
 *     options, declared as a {@link com.exoticworlds.api.v2.feature.OptionFeatureV2}.
 */
@Deprecated
@Broken("No screen shows a Customize button, so a customizer is never opened."
        + " Declare what the player tunes as an api.v2.feature.OptionFeatureV2.")
public final class ShapeCustomizers {

    /** Builds the settings screen for one shape. {@code parent} is the screen to return to when it closes. */
    @FunctionalInterface
    public interface Customizer {
        Screen createScreen(Screen parent);
    }

    /**
     * Registers the customizer for the shape declared under {@code shapeId}.
     *
     * @throws IllegalStateException if the registration boundary has already closed, or {@code shapeId} already has
     *         a customizer
     */
    public static void register(ResourceLocation shapeId, Customizer customizer) {
        CustomizerBridge.register(shapeId, customizer);
    }

    /** The customizer registered for {@code shapeId}, or {@code null} where that shape offers no settings screen. */
    public static @Nullable Customizer of(ResourceLocation shapeId) {
        return CustomizerBridge.of(shapeId);
    }

    private ShapeCustomizers() {
    }
}
