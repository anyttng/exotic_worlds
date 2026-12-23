layout(std140) uniform CuboidStretch {
    vec2 CameraFromVertex;
    vec2 DrawnCamera;
    vec2 TowardPlayer;
    float FarWeight;
    float Turn;
};

vec3 cuboid_terrain_position(vec3 position, vec3 sectionOrigin) {
    vec3 pos = position + sectionOrigin;
    pos.xz = cuboid_stretch(pos.xz + CameraFromVertex, sectionOrigin.xz + CameraFromVertex, TowardPlayer, FarWeight,
            Turn) - DrawnCamera;
    return pos;
}
