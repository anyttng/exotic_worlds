package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2dc;

public record DrawnBounds(double minX, double minZ, double maxX, double maxZ) {
    private static final double SECTION_BLOCKS = 16.0;
    private static final double HALF_TURN = Math.PI;
    private static final double QUARTER_TURN = Math.PI / 2.0;
    private static final double FULL_TURN = 2.0 * Math.PI;

    private record Sector(double nearest, double farthest, double from, double to) {
        double reachAlong(double direction) {
            double fromLimit = Math.IEEEremainder(direction - (this.from + this.to) / 2.0, FULL_TURN);
            boolean isFacing = Math.abs(fromLimit) <= (this.to - this.from) / 2.0;
            double cosine = isFacing ? 1.0 : Math.max(Math.cos(this.from - direction), Math.cos(this.to - direction));
            return cosine * (cosine > 0.0 ? this.farthest : this.nearest);
        }
    }

    public static DrawnBounds of(CornerStretch stretch, Vector2dc towardPlayer, DrawnBounds ground) {
        double ray = Math.atan2(towardPlayer.y(), towardPlayer.x());
        double center = Math.IEEEremainder(
                Math.atan2(ground.minZ + ground.maxZ, ground.minX + ground.maxX) - ray, FULL_TURN);
        double from = center;
        double to = center;
        double farthest = 0.0;
        for (int corner = 0; corner < 4; corner++) {
            double x = corner % 2 == 0 ? ground.minX : ground.maxX;
            double z = corner < 2 ? ground.minZ : ground.maxZ;
            double radius = Math.hypot(x, z);
            if (radius > 0.0) {
                double angle = center + Math.IEEEremainder(Math.atan2(z, x) - ray - center, FULL_TURN);
                from = Math.min(from, angle);
                to = Math.max(to, angle);
                farthest = Math.max(farthest, radius);
            }
        }

        double nearest = Math.hypot(Math.clamp(0.0, ground.minX, ground.maxX), Math.clamp(0.0, ground.minZ, ground.maxZ));
        return ground.isRound(from, to)
                ? new DrawnBounds(-farthest, -farthest, farthest, farthest)
                : around(new Sector(nearest, farthest, ray + from + stretch.rotationAt(from),
                        ray + to + stretch.rotationAt(to)));
    }

    private boolean isRound(double from, double to) {
        boolean isVertexInside = this.minX < 0.0 && this.maxX > 0.0 && this.minZ < 0.0 && this.maxZ > 0.0;
        boolean isWiderThanSection = this.maxX - this.minX > SECTION_BLOCKS || this.maxZ - this.minZ > SECTION_BLOCKS;
        return isVertexInside || (isWiderThanSection && (from < -HALF_TURN || to > HALF_TURN));
    }

    private static DrawnBounds around(Sector sector) {
        return new DrawnBounds(-sector.reachAlong(HALF_TURN), -sector.reachAlong(-QUARTER_TURN),
                sector.reachAlong(0.0), sector.reachAlong(QUARTER_TURN));
    }

    public DrawnBounds moved(double x, double z) {
        return new DrawnBounds(this.minX + x, this.minZ + z, this.maxX + x, this.maxZ + z);
    }
}
