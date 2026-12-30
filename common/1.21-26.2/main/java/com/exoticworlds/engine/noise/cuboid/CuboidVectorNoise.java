package com.exoticworlds.engine.noise.cuboid;

final class CuboidVectorNoise {
    static double alongX(CuboidLattice.Face face, int alongHash, int acrossHash, int xNode, int zNode, double xOffset,
            double yOffset, double zOffset) {
        boolean onXEdge = CuboidNoiseSampler.onXEdge(face, xNode);
        boolean onZEdge = CuboidNoiseSampler.onZEdge(face, zNode);
        if (onXEdge && onZEdge) {
            return 0.0;
        }

        if (onXEdge) {
            double across = CuboidNoiseSampler.row(face, acrossHash, xNode, zNode, xOffset, yOffset, zOffset);
            return (xNode == 0) == (face.xAcross() > 0.0) ? -across : across;
        }

        double along = CuboidNoiseSampler.row(face, alongHash, xNode, zNode, xOffset, yOffset, zOffset);
        return onZEdge ? face.xSign() * along : along;
    }

    static double alongZ(CuboidLattice.Face face, int alongHash, int acrossHash, int xNode, int zNode, double xOffset,
            double yOffset, double zOffset) {
        boolean onXEdge = CuboidNoiseSampler.onXEdge(face, xNode);
        boolean onZEdge = CuboidNoiseSampler.onZEdge(face, zNode);
        if (onXEdge && onZEdge) {
            return 0.0;
        }

        if (onXEdge) {
            return face.zSign() * CuboidNoiseSampler.row(face, alongHash, xNode, zNode, xOffset, yOffset, zOffset);
        }

        double across = CuboidNoiseSampler.row(face, acrossHash, xNode, zNode, xOffset, yOffset, zOffset);
        return onZEdge && (zNode == 0) == (face.zAcross() > 0.0) ? -across : across;
    }

    private CuboidVectorNoise() {
    }
}
