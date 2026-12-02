package com.exoticworlds.shape.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.ResourceLocation;

class DeclaredShapesTest {
    private static final ResourceLocation BAND = ResourceLocation.fromNamespaceAndPath("example_mod", "band");

    @Test
    void aShapeFeaturesAreAttachedToButNobodyDeclaredIsReported() {
        ResourceLocation ghost = ResourceLocation.fromNamespaceAndPath("example_mod", "ghost");

        assertEquals(List.of(ghost), DeclaredShapes.unknownShapes(List.of(BAND, ghost), Set.of(BAND)));
    }
}
