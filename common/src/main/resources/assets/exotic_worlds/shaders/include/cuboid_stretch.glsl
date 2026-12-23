const float CUBOID_HALF_PI = 1.5707963267948966;
const float CUBOID_TWO_PI = 6.283185307179586;
const float CUBOID_SECTION_CENTER = 8.0;
const float CUBOID_VERTEX_RADIUS_SQUARED = 1.0e-6;

float cuboid_angle_from_player(vec2 fromVertex, vec2 towardPlayer) {
    return atan(towardPlayer.x * fromVertex.y - towardPlayer.y * fromVertex.x, dot(towardPlayer, fromVertex));
}

vec2 cuboid_stretch(vec2 fromVertex, vec2 originFromVertex, vec2 towardPlayer, float farWeight, float turn) {
    if (dot(fromVertex, fromVertex) < CUBOID_VERTEX_RADIUS_SQUARED) {
        return fromVertex;
    }

    float angle = cuboid_angle_from_player(fromVertex, towardPlayer);
    float sectionAngle = cuboid_angle_from_player(originFromVertex + CUBOID_SECTION_CENTER, towardPlayer);
    angle += CUBOID_TWO_PI * floor((sectionAngle - angle) / CUBOID_TWO_PI + 0.5);
    float nearRotation = angle / 3.0;
    float farRotation = sign(angle) * max(abs(angle) - CUBOID_HALF_PI, 0.0);
    float rotation = mix(nearRotation, farRotation, farWeight) + turn;
    float cosine = cos(rotation);
    float sine = sin(rotation);
    return vec2(fromVertex.x * cosine - fromVertex.y * sine, fromVertex.x * sine + fromVertex.y * cosine);
}
