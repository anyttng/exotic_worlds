package com.exoticworlds.shape.cuboid.stretch.client;

import org.joml.Vector2dc;

public record StretchValues(Vector2dc cameraFromVertex, Vector2dc drawnCamera, Vector2dc towardPlayer, float farWeight,
        float turn) {
}
