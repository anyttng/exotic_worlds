package com.exoticworlds.shape.flat.border;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.fold.BorderWalls;
import com.exoticworlds.engine.fold.SeamBorder;
import com.exoticworlds.engine.fold.WorldBorders;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;
import com.google.common.math.IntMath;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LatticeBorder implements SeamBorder {
    private final TranslationLattice lattice;
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;
    private volatile @Nullable VoxelShape wall;

    public LatticeBorder(TranslationLattice lattice, double minX, double maxX, double minZ, double maxZ) {
        this.lattice = lattice;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    @Override
    public boolean isInside(double x, double z, double marginBlocks) {
        WrapDomain xDomain = this.lattice.getX();
        WrapDomain zDomain = this.lattice.getZ();
        double dx = x - getCenterX();
        double dz = z - getCenterZ();
        if (xDomain.isCoveringWorld(getSpanX())) {
            return zDomain.isCoveringWorld(getSpanZ()) || isOffsetInside(zDomain.nearestCopy(0.0, dz), getHalfZ(), marginBlocks);
        }

        if (zDomain.isCoveringWorld(getSpanZ())) {
            return this.lattice.isSkewed()
                    ? isSomeSkewInside(xDomain.domainLength, dx, marginBlocks)
                    : isOffsetInside(xDomain.nearestCopy(0.0, dx), getHalfX(), marginBlocks);
        }

        if (!zDomain.isLooped()) {
            return isOffsetInside(dz, getHalfZ(), marginBlocks) && isOffsetInside(xDomain.nearestCopy(0.0, dx), getHalfX(), marginBlocks);
        }

        long firstLaps = (long) Math.floor((dz - getHalfZ() - marginBlocks) / zDomain.domainLength) + 1;
        long lastLaps = (long) Math.floor((dz + getHalfZ() + marginBlocks) / zDomain.domainLength);
        for (long laps = firstLaps; laps <= lastLaps; laps++) {
            if (isOffsetInside(dz - (double) laps * zDomain.domainLength, getHalfZ(), marginBlocks)
                    && isOffsetInside(xDomain.nearestCopy(0.0, dx - (double) laps * this.lattice.getSkew()), getHalfX(),
                    marginBlocks)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public double distanceToEdgeBlocks(double x, double z) {
        WrapDomain zDomain = this.lattice.getZ();
        double dx = x - getCenterX();
        double dz = z - getCenterZ();
        double best = Double.NEGATIVE_INFINITY;
        long first = this.lattice.nearFirst(dx, dz);
        long second = this.lattice.nearSecond(dx, dz);
        for (int index = 0; index < this.lattice.getNearCount(); index++) {
            long laps = this.lattice.nearZLap(first, second, index);
            double zOffsetBlocks = dz - (double) laps * zDomain.domainLength;
            double xOffsetBlocks = this.lattice.getX().nearestCopy(0.0, dx - (double) laps * this.lattice.getSkew());
            best = Math.max(best, Math.min(getHalfX() - Math.abs(xOffsetBlocks), getHalfZ() - Math.abs(zOffsetBlocks)));
        }

        return best;
    }

    @Override
    public Vec3 clamped(double x, double y, double z) {
        Vec3 box = nearestBoxCenter(x, z);
        return new Vec3(
                clampToBox(this.lattice.getX(), getSpanX(), box.x, getHalfX(), x),
                y,
                clampToBox(this.lattice.getZ(), getSpanZ(), box.z, getHalfZ(), z));
    }

    @Override
    public VoxelShape getWall() {
        VoxelShape present = this.wall;
        if (present == null) {
            present = buildWall();
            this.wall = present;
        }

        return present;
    }

    @Override
    public VoxelShape orientWall(VoxelShape wall, double x, double z) {
        return wall;
    }

    private VoxelShape buildWall() {
        AABB box = new AABB(this.minX, 0.0, this.minZ, this.maxX, 0.0, this.maxZ);
        VoxelShape built = Shapes.INFINITY;
        for (int xLaps : neighborLaps(this.lattice.getX())) {
            for (int zLaps : neighborLaps(this.lattice.getZ())) {
                built = BorderWalls.cut(built, BorderWalls.toWholeBlocks(box.move(
                        (double) xLaps * this.lattice.getX().domainLength + (double) zLaps * this.lattice.getSkew(),
                        0.0,
                        (double) zLaps * this.lattice.getZ().domainLength)));
            }
        }

        return built;
    }

    private Vec3 nearestBoxCenter(double x, double z) {
        WrapDomain xDomain = this.lattice.getX();
        WrapDomain zDomain = this.lattice.getZ();
        double boxX = getCenterX();
        double boxZ = getCenterZ();
        double bestGapBlocks = Double.NEGATIVE_INFINITY;
        long first = this.lattice.nearFirst(x - getCenterX(), z - getCenterZ());
        long second = this.lattice.nearSecond(x - getCenterX(), z - getCenterZ());
        for (int index = 0; index < this.lattice.getNearCount(); index++) {
            long laps = this.lattice.nearZLap(first, second, index);
            double copyZ = getCenterZ() + (double) laps * zDomain.domainLength;
            double copyX = xDomain.nearestCopy(x, getCenterX() + (double) laps * this.lattice.getSkew());
            double gapBlocks = Math.min(getHalfX() - Math.abs(x - copyX), getHalfZ() - Math.abs(z - copyZ));
            if (gapBlocks > bestGapBlocks) {
                bestGapBlocks = gapBlocks;
                boxX = copyX;
                boxZ = copyZ;
            }
        }

        return new Vec3(boxX, 0.0, boxZ);
    }

    private boolean isSomeSkewInside(int widthBlocks, double dx, double marginBlocks) {
        int stepBlocks = IntMath.gcd(Math.abs(this.lattice.getSkew()), widthBlocks);
        double spanBlocks = 2.0 * (getHalfX() + marginBlocks);
        return spanBlocks >= stepBlocks || Mth.positiveModulo(dx + getHalfX() + marginBlocks, (double) stepBlocks) < spanBlocks;
    }

    private static int[] neighborLaps(WrapDomain domain) {
        return domain.isLooped() ? new int[] {-1, 0, 1} : new int[] {0};
    }

    private static boolean isOffsetInside(double offsetBlocks, double half, double marginBlocks) {
        return offsetBlocks >= -half - marginBlocks && offsetBlocks < half + marginBlocks;
    }

    private static double clampToBox(WrapDomain domain, double spanBlocks, double center, double half, double coord) {
        if (domain.isCoveringWorld(spanBlocks)) {
            return coord;
        }

        double min = center - half;
        return coord < min ? min : Math.min(coord, center + half - WorldBorders.CLAMP_INSET_BLOCKS);
    }

    private double getCenterX() {
        return (this.minX + this.maxX) / 2.0;
    }

    private double getCenterZ() {
        return (this.minZ + this.maxZ) / 2.0;
    }

    private double getSpanX() {
        return this.maxX - this.minX;
    }

    private double getSpanZ() {
        return this.maxZ - this.minZ;
    }

    private double getHalfX() {
        return getSpanX() / 2.0;
    }

    private double getHalfZ() {
        return getSpanZ() / 2.0;
    }
}
