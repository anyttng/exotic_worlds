package com.exoticworlds.shape.cuboid.stretch;

import java.util.List;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFace.BoxVector;
import com.exoticworlds.shape.cuboid.fold.CuboidFace.Side;
import com.exoticworlds.shape.cuboid.fold.CuboidVertex;

import net.minecraft.util.Mth;

public record VertexApproach(BoxVector vertex, Vector2dc fromVertex, Vector2dc towardPlayer, double coneAngle) {
    private static final double QUARTER_TURN = Math.PI / 2.0;
    private static final int QUARTERS = 4;
    private static final double DIRECTION_BLOCKS = 1.0e-3;

    private record Quadrant(boolean isEastward, boolean isSouthward) {
        int startQuarter() {
            if (this.isSouthward) {
                return this.isEastward ? 0 : 1;
            }

            return this.isEastward ? 3 : 2;
        }

        Vector2d diagonal() {
            return new Vector2d(this.isEastward ? 1.0 : -1.0, this.isSouthward ? 1.0 : -1.0);
        }
    }

    public static @Nullable VertexApproach nearest(CuboidAtlas atlas, double x, double z) {
        CuboidFace face = atlas.faceAt(Mth.floor(x), Mth.floor(z));
        if (face == null) {
            return null;
        }

        double localX = x - face.minBlockX();
        double localZ = z - face.minBlockZ();
        Quadrant quadrant = new Quadrant(localX * 2.0 < face.widthBlocks(), localZ * 2.0 < face.depthBlocks());
        BoxVector vertex = cornerOf(face, quadrant);
        Vector2d fromVertex = new Vector2d(
                quadrant.isEastward() ? localX : localX - face.widthBlocks(),
                quadrant.isSouthward() ? localZ : localZ - face.depthBlocks());
        Vector2d toward = fromVertex.length() < DIRECTION_BLOCKS ? quadrant.diagonal() : new Vector2d(fromVertex);
        double start = quadrant.startQuarter() * QUARTER_TURN;
        double insideFace = CornerStretch.angleBetween(new Vector2d(Math.cos(start), Math.sin(start)), toward);
        return new VertexApproach(vertex, fromVertex, toward,
                sectorOf(atlas, vertex, face.side()) * QUARTER_TURN + insideFace);
    }

    public double distance() {
        return this.fromVertex.length();
    }

    private static int sectorOf(CuboidAtlas atlas, BoxVector vertex, Side side) {
        List<Side> sides = sidesAt(atlas, vertex);
        CuboidFace first = faceOf(atlas, sides.getFirst());
        if (first.side() == side) {
            return 0;
        }

        BoxVector firstEnd = edgeOf(first, quadrantAt(first, vertex).startQuarter() + 1);
        CuboidFace face = faceOf(atlas, side);
        return edgeOf(face, quadrantAt(face, vertex).startQuarter()).equals(firstEnd) ? 1 : 2;
    }

    private static List<Side> sidesAt(CuboidAtlas atlas, BoxVector point) {
        for (CuboidVertex vertex : atlas.vertices()) {
            if (vertex.point().equals(point)) {
                return vertex.faces();
            }
        }

        throw new IllegalArgumentException("The atlas has no vertex at " + point);
    }

    private static CuboidFace faceOf(CuboidAtlas atlas, Side side) {
        for (CuboidFace face : atlas.faces()) {
            if (face.side() == side) {
                return face;
            }
        }

        throw new IllegalArgumentException("The atlas has no " + side + " face");
    }

    private static Quadrant quadrantAt(CuboidFace face, BoxVector vertex) {
        for (boolean isEastward : new boolean[] {true, false}) {
            for (boolean isSouthward : new boolean[] {true, false}) {
                Quadrant quadrant = new Quadrant(isEastward, isSouthward);
                if (cornerOf(face, quadrant).equals(vertex)) {
                    return quadrant;
                }
            }
        }

        throw new IllegalArgumentException(face.side() + " has no corner at " + vertex);
    }

    private static BoxVector cornerOf(CuboidFace face, Quadrant quadrant) {
        return face.boxPoint(quadrant.isEastward() ? 0 : face.widthBlocks(),
                quadrant.isSouthward() ? 0 : face.depthBlocks());
    }

    private static BoxVector edgeOf(CuboidFace face, int quarter) {
        BoxVector along = quarter % 2 == 0 ? face.alongX() : face.alongZ();
        return quarter % QUARTERS < 2 ? along : new BoxVector(-along.a(), -along.b(), -along.c());
    }
}
