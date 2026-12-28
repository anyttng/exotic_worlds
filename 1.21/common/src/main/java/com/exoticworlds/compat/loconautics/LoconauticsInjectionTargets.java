package com.exoticworlds.compat.loconautics;

public final class LoconauticsInjectionTargets {
    public static final String POSE_TRANSFORM_POSITION_INVERSE =
            "Ldev/ryanhcode/sable/companion/math/Pose3d;transformPositionInverse"
                    + "(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";

    public static final String POSE_TRANSFORM_POSITION_INVERSE_INTO =
            "Ldev/ryanhcode/sable/companion/math/Pose3d;transformPositionInverse"
                    + "(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;";

    public static final String RAIL_CARRIAGE_AT =
            "Lcom/lycoris/loconautics/trainphysics/rail/RailCarriage;at"
                    + "(Lcom/simibubi/create/content/trains/graph/TrackGraphLocation;"
                    + "Lnet/minecraft/world/phys/Vec3;DD)"
                    + "Lcom/lycoris/loconautics/trainphysics/rail/RailCarriage;";

    public static final String TRACK_EDGE_GET_POSITION =
            "Lcom/simibubi/create/content/trains/graph/TrackEdge;getPosition"
                    + "(Lcom/simibubi/create/content/trains/graph/TrackGraph;D)"
                    + "Lnet/minecraft/world/phys/Vec3;";

    private LoconauticsInjectionTargets() {
    }
}
