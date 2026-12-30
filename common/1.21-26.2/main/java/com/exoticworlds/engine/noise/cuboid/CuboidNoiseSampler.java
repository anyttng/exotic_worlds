package com.exoticworlds.engine.noise.cuboid;

import com.exoticworlds.core.fold.cuboid.CuboidFace.BoxVector;
import com.exoticworlds.engine.noise.PerlinMath;

import net.minecraft.util.Mth;

public final class CuboidNoiseSampler {
    public enum Part {
        VALUE,
        SECOND_VALUE,
        WARP_X,
        WARP_Z
    }

    private static final int VERTEX_SIGN_BIT = 1;

    private static final double NO_Y_SCALE = 0.0;

    public static double sample(Part part, CuboidLattice lattice, int atlasFace, double localX, double y, double localZ,
            double yScale, double yFudge) {
        CuboidLattice.Face face = lattice.faces()[atlasFace];
        double xs = localX * face.xRatio();
        double ys = y + lattice.yOffset();
        double zs = localZ * face.zRatio();
        int xCell = Mth.clamp(Mth.floor(xs), 0, face.xCells() - 1);
        long yCell = Mth.lfloor(ys);
        int zCell = Mth.clamp(Mth.floor(zs), 0, face.zCells() - 1);
        double xFrac = xs - xCell;
        double yRelative = ys - yCell;
        double zFrac = zs - zCell;
        double yFrac = yScale == NO_Y_SCALE ? yRelative : yRelative - PerlinMath.fudgeY(yFudge, yRelative, yScale);
        byte[] permutations = lattice.permutations();
        double d000 = corner(part, permutations, face, xCell, yCell, zCell, xFrac, yFrac, zFrac);
        double d100 = corner(part, permutations, face, xCell + 1, yCell, zCell, xFrac - 1.0, yFrac, zFrac);
        double d010 = corner(part, permutations, face, xCell, yCell + 1L, zCell, xFrac, yFrac - 1.0, zFrac);
        double d110 = corner(part, permutations, face, xCell + 1, yCell + 1L, zCell, xFrac - 1.0, yFrac - 1.0, zFrac);
        double d001 = corner(part, permutations, face, xCell, yCell, zCell + 1, xFrac, yFrac, zFrac - 1.0);
        double d101 = corner(part, permutations, face, xCell + 1, yCell, zCell + 1, xFrac - 1.0, yFrac, zFrac - 1.0);
        double d011 = corner(part, permutations, face, xCell, yCell + 1L, zCell + 1, xFrac, yFrac - 1.0, zFrac - 1.0);
        double d111 = corner(part, permutations, face, xCell + 1, yCell + 1L, zCell + 1, xFrac - 1.0, yFrac - 1.0,
                zFrac - 1.0);
        return Mth.lerp3(Mth.smoothstep(xFrac), Mth.smoothstep(yRelative), Mth.smoothstep(zFrac),
                d000, d100, d010, d110, d001, d101, d011, d111);
    }

    private static double corner(Part part, byte[] permutations, CuboidLattice.Face face, int xNode, long yNode,
            int zNode, double xOffset, double yOffset, double zOffset) {
        int hash = hash(permutations, face, xNode, yNode, zNode);
        return switch (part) {
            case VALUE -> value(face, hash, xNode, zNode, xOffset, yOffset, zOffset);
            case SECOND_VALUE -> value(face, PerlinMath.getPermutation(permutations, hash), xNode, zNode, xOffset,
                    yOffset, zOffset);
            case WARP_X -> CuboidVectorNoise.alongX(face, hash, PerlinMath.getPermutation(permutations, hash), xNode,
                    zNode, xOffset, yOffset, zOffset);
            case WARP_Z -> CuboidVectorNoise.alongZ(face, hash, PerlinMath.getPermutation(permutations, hash), xNode,
                    zNode, xOffset, yOffset, zOffset);
        };
    }

    private static double value(CuboidLattice.Face face, int hash, int xNode, int zNode, double xOffset,
            double yOffset, double zOffset) {
        if (onXEdge(face, xNode) && onZEdge(face, zNode)) {
            return (hash & VERTEX_SIGN_BIT) == 0 ? yOffset : -yOffset;
        }

        return row(face, hash, xNode, zNode, xOffset, yOffset, zOffset);
    }

    static boolean onXEdge(CuboidLattice.Face face, int xNode) {
        return xNode == 0 || xNode == face.xCells();
    }

    static boolean onZEdge(CuboidLattice.Face face, int zNode) {
        return zNode == 0 || zNode == face.zCells();
    }

    static double row(CuboidLattice.Face face, int hash, int xNode, int zNode, double xOffset, double yOffset,
            double zOffset) {
        int[] gradient = PerlinMath.getGradient(hash);
        if (onXEdge(face, xNode)) {
            double across = xNode == 0 ? -face.xAcross() : face.xAcross();
            return gradient[0] * zOffset * face.zSign() + gradient[1] * yOffset + gradient[2] * xOffset * across;
        }

        if (onZEdge(face, zNode)) {
            double across = zNode == 0 ? -face.zAcross() : face.zAcross();
            return gradient[0] * xOffset * face.xSign() + gradient[1] * yOffset + gradient[2] * zOffset * across;
        }

        return gradient[0] * xOffset + gradient[1] * yOffset + gradient[2] * zOffset;
    }

    private static int hash(byte[] permutations, CuboidLattice.Face face, int xNode, long yNode, int zNode) {
        BoxVector origin = face.origin();
        BoxVector alongX = face.alongX();
        BoxVector alongZ = face.alongZ();
        int a = origin.a() + xNode * alongX.a() + zNode * alongZ.a();
        int b = origin.b() + xNode * alongX.b() + zNode * alongZ.b();
        int c = origin.c() + xNode * alongX.c() + zNode * alongZ.c();
        return PerlinMath.getPermutation(permutations, PerlinMath.getPermutation(permutations,
                PerlinMath.getPermutation(permutations, PerlinMath.getPermutation(permutations, a) + b) + c) + yNode);
    }

    private CuboidNoiseSampler() {
    }
}
