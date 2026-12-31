package com.exoticworlds.shape.cuboid.fold;

import java.util.List;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidEdge;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.core.fold.SeamTransform;

import net.minecraft.core.Direction;

public final class CuboidCrossings {
    public static final int WEST = 0;
    public static final int EAST = 1;
    public static final int NORTH = 2;
    public static final int SOUTH = 3;

    private static final int SIDES = 4;

    public record Crossing(int face, SeamTransform transform) {
    }

    private final Crossing[][] crossings;

    private CuboidCrossings(Crossing[][] crossings) {
        this.crossings = crossings;
    }

    public static CuboidCrossings of(CuboidAtlas atlas) {
        List<CuboidFace> faces = atlas.faces();
        Crossing[][] crossings = new Crossing[faces.size()][SIDES];
        for (CuboidEdge edge : atlas.edges()) {
            int first = indexOf(faces, edge.first());
            int second = indexOf(faces, edge.second());
            crossings[first][sideOf(edge.firstSide())] = new Crossing(second, edge.transform());
            crossings[second][sideOf(edge.secondSide())] = new Crossing(first, edge.transform().inverse());
        }

        return new CuboidCrossings(crossings);
    }

    public Crossing at(int atlasFace, int side) {
        return this.crossings[atlasFace][side];
    }

    public static int westOrEast(double x, int minBlockX) {
        return x < minBlockX ? WEST : EAST;
    }

    public static int northOrSouth(double z, int minBlockZ) {
        return z < minBlockZ ? NORTH : SOUTH;
    }

    private static int indexOf(List<CuboidFace> faces, CuboidFace.Side side) {
        for (int i = 0; i < faces.size(); i++) {
            if (faces.get(i).side() == side) {
                return i;
            }
        }

        throw new IllegalArgumentException("The atlas has no " + side + " face");
    }

    private static int sideOf(Direction side) {
        return switch (side) {
            case WEST -> WEST;
            case EAST -> EAST;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            default -> throw new IllegalArgumentException("A face has no " + side + " edge");
        };
    }
}
