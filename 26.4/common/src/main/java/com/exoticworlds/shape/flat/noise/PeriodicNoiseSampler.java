package com.exoticworlds.shape.flat.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.PerlinMath;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.engine.noise.SlotAxis;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.GradientNoise;

public final class PeriodicNoiseSampler {
    public static final long UNBOUNDED_PERIOD = 0L;

    static final long HELD_PERIOD = -1L;

    static final long MAX_INDEXED_PERIOD = 1L << 36;

    private static final int X_SLOT = 0;
    private static final int Y_SLOT = 1;
    private static final int Z_SLOT = 2;
    private static final int NO_SLOT = -1;

    private static final int PERMUTATION_MASK = 0xFF;
    private static final int PAIR_SHIFT = 8;

    private static final double UNCORRECTED = 1.0;

    private static final double NO_ANCHOR = 0.0;

    public static PeriodicLattice lattice(byte[] permutations, double xOffset, double yOffset, double zOffset,
            double fudgeYScale, PeriodicFold fold, NoiseFrame frame, double scale, LapFloor floor) {
        TranslationLattice translations = fold.getBlockLattice();
        return frame.isDefault()
                ? worldLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale, translations, frame, scale,
                        floor)
                : slottedLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale, translations, frame, scale,
                        floor);
    }

    public static PeriodicLattice closedLattice(byte[] permutations, double xOffset, double yOffset, double zOffset,
            double fudgeYScale, TranslationLattice translations, long xPeriod, long zPeriod, double openScale) {
        PeriodicLattice.Axis xAxis = PeriodicLattice.Axis.of(true, translations.getX(), xPeriod, openScale);
        PeriodicLattice.Axis zAxis = PeriodicLattice.Axis.of(true, translations.getZ(), zPeriod, openScale);
        PeriodicLattice.Shear shear = translations.isSkewed()
                ? PeriodicLattice.Shear.of(translations, X_SLOT, Z_SLOT, xPeriod, zPeriod)
                : null;
        return new PeriodicLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale, xAxis,
                PeriodicLattice.Axis.PASS_THROUGH, zAxis, UNCORRECTED, NO_ANCHOR, shear);
    }

    private static PeriodicLattice slottedLattice(byte[] permutations, double xOffset, double yOffset,
            double zOffset, double fudgeYScale, TranslationLattice translations, NoiseFrame frame, double scale,
            LapFloor floor) {
        SlotAxes axes = frame.axes();
        PeriodicLattice.Axis xAxis = slotAxis(axes.x(), translations, frame, scale, floor);
        PeriodicLattice.Axis yAxis = slotAxis(axes.y(), translations, frame, scale, floor);
        PeriodicLattice.Axis zAxis = slotAxis(axes.z(), translations, frame, scale, floor);
        return new PeriodicLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale, xAxis, yAxis, zAxis,
                1.0, 0.0, slotShear(translations, axes, xAxis, yAxis, zAxis));
    }

    private static PeriodicLattice worldLattice(byte[] permutations, double xOffset, double yOffset,
            double zOffset, double fudgeYScale, TranslationLattice translations, NoiseFrame frame, double scale,
            LapFloor floor) {
        WrapDomain xDomain = translations.getX();
        WrapDomain zDomain = translations.getZ();
        long xPeriod = period(xDomain, scale, floor);
        long zPeriod = period(zDomain, scale, floor);
        double verticalShare = frame.verticalShare();
        double correction = OctaveVarianceCorrection.factor(xDomain, zDomain, scale, verticalShare);
        double anchorGain = OctaveVarianceCorrection.anchorGain(xDomain, zDomain, scale, verticalShare);
        PeriodicLattice.Axis xAxis = PeriodicLattice.Axis.of(true, xDomain, xPeriod, scale);
        PeriodicLattice.Axis zAxis = PeriodicLattice.Axis.of(true, zDomain, zPeriod, scale);
        if (translations.isSkewed()) {
            PeriodicLattice.Shear shear = PeriodicLattice.Shear.of(translations, X_SLOT, Z_SLOT, xPeriod, zPeriod);
            double anchor = anchorGain > 0.0
                    ? anchorGain * sample(new PeriodicLattice(permutations, xOffset, yOffset, zOffset, PerlinMath.NO_FUDGE,
                            xAxis, PeriodicLattice.Axis.PASS_THROUGH, zAxis, 1.0, 0.0, shear), 0.0, 0.0, 0.0, 0.0)
                    : 0.0;
            return new PeriodicLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale,
                    xAxis, PeriodicLattice.Axis.PASS_THROUGH, zAxis, correction, anchor, shear);
        }

        double anchor = anchorGain > 0.0
                ? anchorGain * anchorSample(permutations, xDomain, zDomain, xPeriod, zPeriod, scale, xOffset, yOffset,
                        zOffset)
                : 0.0;
        return new PeriodicLattice(permutations, xOffset, yOffset, zOffset, fudgeYScale,
                xAxis, PeriodicLattice.Axis.PASS_THROUGH, zAxis, correction, anchor, null);
    }

    private static PeriodicLattice.Axis slotAxis(SlotAxis axis, TranslationLattice translations, NoiseFrame frame,
            double scale, LapFloor floor) {
        WrapDomain domain = SlotDomains.getDomain(translations, axis);
        double slotScale = scale / AxisDivisors.of(frame.divisors()).along(axis);
        return PeriodicLattice.Axis.of(axis.hasWorldAxis(), domain, period(domain, slotScale, floor), slotScale);
    }

    private static PeriodicLattice.@Nullable Shear slotShear(TranslationLattice translations, SlotAxes axes,
            PeriodicLattice.Axis... slotAxes) {
        if (!translations.isSkewed()) {
            return null;
        }

        int xSlot = slotOf(axes, SlotAxis.X);
        int zSlot = slotOf(axes, SlotAxis.Z);
        if (xSlot < 0 || zSlot < 0) {
            throw new IllegalStateException("A skewed lattice closes only on a frame carrying both world axes, got "
                    + axes);
        }

        return PeriodicLattice.Shear.of(translations, xSlot, zSlot, slotAxes[xSlot].period(),
                slotAxes[zSlot].period());
    }

    private static int slotOf(SlotAxes axes, SlotAxis axis) {
        if (axes.x() == axis) {
            return X_SLOT;
        }

        if (axes.y() == axis) {
            return Y_SLOT;
        }

        return axes.z() == axis ? Z_SLOT : NO_SLOT;
    }

    public static float sampleLattice(byte[] permutations, double xs, double ys, double zs, long xPeriod,
            long zPeriod) {
        long cellX = Mth.lfloor(xs);
        long cellY = Mth.lfloor(ys);
        long cellZ = Mth.lfloor(zs);
        float yFrac = (float) (ys - cellY);
        return sampleAndLerp(permutations, cellX, cellY, cellZ, (float) (xs - cellX), yFrac, (float) (zs - cellZ),
                yFrac, xPeriod, UNBOUNDED_PERIOD, zPeriod);
    }

    public static float sample(PeriodicLattice lattice, double x, double y, double z, double originalY) {
        PeriodicLattice.Shear shear = lattice.shear();
        if (shear != null) {
            return sampleSheared(lattice, shear, x, y, z, originalY);
        }

        double xs = lattice.x().coord(x) + lattice.xOffset();
        double ys = lattice.y().coord(y) + lattice.yOffset();
        double zs = lattice.z().coord(z) + lattice.zOffset();
        long cellX = Mth.lfloor(xs);
        long cellY = Mth.lfloor(ys);
        long cellZ = Mth.lfloor(zs);
        float xFrac = (float) (xs - cellX);
        double yRelative = ys - cellY;
        float zFrac = (float) (zs - cellZ);
        float yFracFudged = fudgedFrac(yRelative, originalY, lattice.fudgeYScale());
        float noise = sampleAndLerp(lattice.permutations(), cellX, cellY, cellZ, xFrac, yFracFudged, zFrac,
                (float) yRelative, lattice.x().period(), lattice.y().period(), lattice.z().period());
        return (float) (lattice.correction() * noise) + (float) lattice.anchor();
    }

    public static void addColumnsToVolume(PeriodicLattice lattice, double frequency, float amplitude, double yScale,
            DensityBuffer buffer, DensityVolume volume) {
        LatticeColumn column = new LatticeColumn(lattice, volume);
        int index = 0;
        for (int x = 0; x < volume.sizeX(); x++) {
            for (int z = 0; z < volume.sizeZ(); z++) {
                column.startColumn(x, z);
                for (int y = 0; y < volume.sizeY(); y++) {
                    double octaveY = volume.blockY(y) * yScale * frequency;
                    buffer.addTo(index++, amplitude * column.sample(GradientNoise.wrap(octaveY), octaveY));
                }
            }
        }
    }

    private static final class LatticeColumn {
        private final PeriodicLattice lattice;
        private final byte[] permutations;
        private final float[] xFracs;
        private final int[] x0s;
        private final int[] x1s;
        private final float[] zFracs;
        private final long[] z0s;
        private final long[] z1s;
        private float xFrac;
        private int x0;
        private int x1;
        private float zFrac;
        private long z0;
        private long z1;
        private boolean hasCorners;
        private long cellY;
        private int h000;
        private int h100;
        private int h010;
        private int h110;
        private int h001;
        private int h101;
        private int h011;
        private int h111;

        LatticeColumn(PeriodicLattice lattice, DensityVolume volume) {
            this.lattice = lattice;
            this.permutations = lattice.permutations();
            int sizeX = volume.sizeX();
            this.xFracs = new float[sizeX];
            this.x0s = new int[sizeX];
            this.x1s = new int[sizeX];
            long xPeriod = lattice.x().period();
            for (int x = 0; x < sizeX; x++) {
                double xs = lattice.x().coord(volume.blockX(x)) + lattice.xOffset();
                long cellX = Mth.lfloor(xs);
                long xWrapped = wrapCell(cellX, xPeriod);
                this.xFracs[x] = (float) (xs - cellX);
                this.x0s[x] = PerlinMath.getPermutation(this.permutations, xWrapped);
                this.x1s[x] = PerlinMath.getPermutation(this.permutations, nextCell(xWrapped, xPeriod));
            }

            int sizeZ = volume.sizeZ();
            this.zFracs = new float[sizeZ];
            this.z0s = new long[sizeZ];
            this.z1s = new long[sizeZ];
            long zPeriod = lattice.z().period();
            for (int z = 0; z < sizeZ; z++) {
                double zs = lattice.z().coord(volume.blockZ(z)) + lattice.zOffset();
                long cellZ = Mth.lfloor(zs);
                this.zFracs[z] = (float) (zs - cellZ);
                this.z0s[z] = wrapCell(cellZ, zPeriod);
                this.z1s[z] = nextCell(this.z0s[z], zPeriod);
            }
        }

        void startColumn(int volumeX, int volumeZ) {
            this.xFrac = this.xFracs[volumeX];
            this.x0 = this.x0s[volumeX];
            this.x1 = this.x1s[volumeX];
            this.zFrac = this.zFracs[volumeZ];
            this.z0 = this.z0s[volumeZ];
            this.z1 = this.z1s[volumeZ];
            this.hasCorners = false;
        }

        float sample(double slotY, double originalY) {
            double ys = this.lattice.y().coord(slotY) + this.lattice.yOffset();
            long cellY = Mth.lfloor(ys);
            double yRelative = ys - cellY;
            if (!this.hasCorners || cellY != this.cellY) {
                hashCorners(cellY);
            }

            float yFracFudged = fudgedFrac(yRelative, originalY, this.lattice.fudgeYScale());
            float noise = blend(this.h000, this.h100, this.h010, this.h110, this.h001, this.h101, this.h011,
                    this.h111, this.xFrac, yFracFudged, this.zFrac, (float) yRelative);
            return (float) (this.lattice.correction() * noise) + (float) this.lattice.anchor();
        }

        private void hashCorners(long cellY) {
            long yPeriod = this.lattice.y().period();
            long y0 = wrapCell(cellY, yPeriod);
            long y1 = nextCell(y0, yPeriod);
            int xy00 = PerlinMath.getPermutation(this.permutations, this.x0 + y0);
            int xy01 = PerlinMath.getPermutation(this.permutations, this.x0 + y1);
            int xy10 = PerlinMath.getPermutation(this.permutations, this.x1 + y0);
            int xy11 = PerlinMath.getPermutation(this.permutations, this.x1 + y1);
            this.h000 = PerlinMath.getPermutation(this.permutations, xy00 + this.z0);
            this.h100 = PerlinMath.getPermutation(this.permutations, xy10 + this.z0);
            this.h010 = PerlinMath.getPermutation(this.permutations, xy01 + this.z0);
            this.h110 = PerlinMath.getPermutation(this.permutations, xy11 + this.z0);
            this.h001 = PerlinMath.getPermutation(this.permutations, xy00 + this.z1);
            this.h101 = PerlinMath.getPermutation(this.permutations, xy10 + this.z1);
            this.h011 = PerlinMath.getPermutation(this.permutations, xy01 + this.z1);
            this.h111 = PerlinMath.getPermutation(this.permutations, xy11 + this.z1);
            this.cellY = cellY;
            this.hasCorners = true;
        }
    }

    private static float fudgedFrac(double yRelative, double originalY, double fudgeYScale) {
        return fudgeYScale == PerlinMath.NO_FUDGE
                ? (float) yRelative
                : (float) (yRelative - PerlinMath.fudgeY(originalY, yRelative, fudgeYScale));
    }

    private static float sampleSheared(PeriodicLattice lattice, PeriodicLattice.Shear shear, double x, double y,
            double z, double originalY) {
        double worldX = slotValue(shear.xSlot(), x, y, z);
        double worldZ = slotValue(shear.zSlot(), x, y, z);
        double noiseX = shear.noiseX(worldX, worldZ);
        double noiseZ = shear.noiseZ(worldZ);
        double xs = shearedCoord(X_SLOT, shear, lattice.x(), x, noiseX, noiseZ) + lattice.xOffset();
        double ys = shearedCoord(Y_SLOT, shear, lattice.y(), y, noiseX, noiseZ) + lattice.yOffset();
        double zs = shearedCoord(Z_SLOT, shear, lattice.z(), z, noiseX, noiseZ) + lattice.zOffset();
        long cellX = Mth.lfloor(xs);
        long cellY = Mth.lfloor(ys);
        long cellZ = Mth.lfloor(zs);
        float xFrac = (float) (xs - cellX);
        double yRelative = ys - cellY;
        float zFrac = (float) (zs - cellZ);
        float yFracFudged = fudgedFrac(yRelative, originalY, lattice.fudgeYScale());
        byte[] permutations = lattice.permutations();
        int xSlot = shear.xSlot();
        int zSlot = shear.zSlot();
        int freeSlot = X_SLOT + Y_SLOT + Z_SLOT - xSlot - zSlot;
        long xPairCell = slotCell(xSlot, cellX, cellY, cellZ);
        long zPairCell = slotCell(zSlot, cellX, cellY, cellZ);
        int pair00 = reducedPair(shear, xPairCell, zPairCell);
        int pair10 = reducedPair(shear, xPairCell + 1L, zPairCell);
        int pair01 = reducedPair(shear, xPairCell, zPairCell + 1L);
        int pair11 = reducedPair(shear, xPairCell + 1L, zPairCell + 1L);
        long freeCell = slotCell(freeSlot, cellX, cellY, cellZ);
        long freePeriod = getAxis(freeSlot, lattice).period();
        long free0 = wrapCell(freeCell, freePeriod);
        long free1 = wrapCell(freeCell + 1L, freePeriod);
        float d000 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                0, 0, 0), xFrac, yFracFudged, zFrac);
        float d100 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                1, 0, 0), xFrac - 1.0F, yFracFudged, zFrac);
        float d010 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                0, 1, 0), xFrac, yFracFudged - 1.0F, zFrac);
        float d110 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                1, 1, 0), xFrac - 1.0F, yFracFudged - 1.0F, zFrac);
        float d001 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                0, 0, 1), xFrac, yFracFudged, zFrac - 1.0F);
        float d101 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                1, 0, 1), xFrac - 1.0F, yFracFudged, zFrac - 1.0F);
        float d011 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                0, 1, 1), xFrac, yFracFudged - 1.0F, zFrac - 1.0F);
        float d111 = gradDot(cornerHash(permutations, xSlot, zSlot, pair00, pair10, pair01, pair11, free0, free1,
                1, 1, 1), xFrac - 1.0F, yFracFudged - 1.0F, zFrac - 1.0F);
        float noise = Mth.lerp3(Mth.smoothstep(xFrac), Mth.smoothstep((float) yRelative), Mth.smoothstep(zFrac),
                d000, d100, d010, d110, d001, d101, d011, d111);
        return (float) (lattice.correction() * noise) + (float) lattice.anchor();
    }

    private static double slotValue(int slot, double x, double y, double z) {
        return switch (slot) {
            case X_SLOT -> x;
            case Y_SLOT -> y;
            default -> z;
        };
    }

    private static double shearedCoord(int slot, PeriodicLattice.Shear shear, PeriodicLattice.Axis axis,
            double input, double noiseX, double noiseZ) {
        if (slot == shear.xSlot()) {
            return noiseX;
        }

        return slot == shear.zSlot() ? noiseZ : axis.coord(input);
    }

    private static int reducedPair(PeriodicLattice.Shear shear, long cellX, long cellZ) {
        long laps = Math.floorDiv(cellZ, shear.zPeriod());
        long reducedZ = cellZ - laps * shear.zPeriod();
        long reducedX = Math.floorMod(cellX - laps * shear.skewCells(), shear.xPeriod());
        return (int) (reducedX & PERMUTATION_MASK) | (int) (reducedZ & PERMUTATION_MASK) << PAIR_SHIFT;
    }

    private static int cornerHash(byte[] permutations, int xSlot, int zSlot, int pair00, int pair10, int pair01,
            int pair11, long free0, long free1, int dx, int dy, int dz) {
        int xStep = slotStep(xSlot, dx, dy, dz);
        int zStep = slotStep(zSlot, dx, dy, dz);
        int pair = xStep == 0 ? (zStep == 0 ? pair00 : pair01) : (zStep == 0 ? pair10 : pair11);
        long free = slotStep(X_SLOT + Y_SLOT + Z_SLOT - xSlot - zSlot, dx, dy, dz) == 0 ? free0 : free1;
        long x = pairedCell(X_SLOT, xSlot, zSlot, pair, free);
        long y = pairedCell(Y_SLOT, xSlot, zSlot, pair, free);
        long z = pairedCell(Z_SLOT, xSlot, zSlot, pair, free);
        return PerlinMath.getPermutation(permutations, PerlinMath.getPermutation(permutations, PerlinMath.getPermutation(permutations, x) + y) + z);
    }

    private static int slotStep(int slot, int dx, int dy, int dz) {
        return switch (slot) {
            case X_SLOT -> dx;
            case Y_SLOT -> dy;
            default -> dz;
        };
    }

    private static long pairedCell(int slot, int xSlot, int zSlot, int pair, long free) {
        if (slot == xSlot) {
            return pair & PERMUTATION_MASK;
        }

        return slot == zSlot ? pair >>> PAIR_SHIFT : free;
    }

    private static PeriodicLattice.Axis getAxis(int slot, PeriodicLattice lattice) {
        return switch (slot) {
            case X_SLOT -> lattice.x();
            case Y_SLOT -> lattice.y();
            default -> lattice.z();
        };
    }

    private static long slotCell(int slot, long cellX, long cellY, long cellZ) {
        return switch (slot) {
            case X_SLOT -> cellX;
            case Y_SLOT -> cellY;
            default -> cellZ;
        };
    }

    private static float anchorSample(byte[] permutations, WrapDomain xDomain, WrapDomain zDomain,
            long xPeriod, long zPeriod, double scale, double xOffset, double yOffset, double zOffset) {
        double xs = foldAndScale(xDomain, xPeriod, scale, 0.0) + xOffset;
        double zs = foldAndScale(zDomain, zPeriod, scale, 0.0) + zOffset;
        long cellX = Mth.lfloor(xs);
        long cellZ = Mth.lfloor(zs);
        long cellY = Mth.lfloor(yOffset);
        float yFrac = (float) (yOffset - cellY);
        return sampleAndLerp(permutations, cellX, cellY, cellZ, (float) (xs - cellX), yFrac, (float) (zs - cellZ),
                yFrac, xPeriod, UNBOUNDED_PERIOD, zPeriod);
    }

    public static long period(WrapDomain domain, double scale, LapFloor floor) {
        if (!domain.isLooped()) {
            return UNBOUNDED_PERIOD;
        }

        long rounded = Math.round(domain.domainLength * scale);
        return rounded < 2L ? floor.period : rounded;
    }

    public static double ratio(WrapDomain domain, long period) {
        return isClosed(period) ? (double) period / domain.domainLength : 0.0;
    }

    public static double foldAndScale(WrapDomain domain, long period, double scale, double coord) {
        return foldAndScale(domain, period, scale, ratio(domain, period), coord);
    }

    static double foldAndScale(WrapDomain domain, long period, double scale, double ratio, double coord) {
        return period == UNBOUNDED_PERIOD
                ? GradientNoise.wrap(coord * scale)
                : folded(domain, period, ratio, coord);
    }

    public static double foldAndScaleSimplex(WrapDomain domain, long period, double scale, double ratio, double coord) {
        return period == UNBOUNDED_PERIOD ? coord * scale : folded(domain, period, ratio, coord);
    }

    private static double folded(WrapDomain domain, long period, double ratio, double coord) {
        return period == HELD_PERIOD ? 0.0 : domain.fold(coord) * ratio;
    }

    private static float sampleAndLerp(byte[] permutations, long cellX, long cellY, long cellZ,
            float xFrac, float yFracFudged, float zFrac, float yFracOriginal,
            long xPeriod, long yPeriod, long zPeriod) {
        long xWrapped = wrapCell(cellX, xPeriod);
        int x0 = PerlinMath.getPermutation(permutations, xWrapped);
        int x1 = PerlinMath.getPermutation(permutations, nextCell(xWrapped, xPeriod));
        long y0 = wrapCell(cellY, yPeriod);
        long y1 = nextCell(y0, yPeriod);
        int xy00 = PerlinMath.getPermutation(permutations, x0 + y0);
        int xy01 = PerlinMath.getPermutation(permutations, x0 + y1);
        int xy10 = PerlinMath.getPermutation(permutations, x1 + y0);
        int xy11 = PerlinMath.getPermutation(permutations, x1 + y1);
        long z0 = wrapCell(cellZ, zPeriod);
        long z1 = nextCell(z0, zPeriod);
        return blend(PerlinMath.getPermutation(permutations, xy00 + z0),
                PerlinMath.getPermutation(permutations, xy10 + z0),
                PerlinMath.getPermutation(permutations, xy01 + z0),
                PerlinMath.getPermutation(permutations, xy11 + z0),
                PerlinMath.getPermutation(permutations, xy00 + z1),
                PerlinMath.getPermutation(permutations, xy10 + z1),
                PerlinMath.getPermutation(permutations, xy01 + z1),
                PerlinMath.getPermutation(permutations, xy11 + z1),
                xFrac, yFracFudged, zFrac, yFracOriginal);
    }

    private static float blend(int h000, int h100, int h010, int h110, int h001, int h101, int h011, int h111,
            float xFrac, float yFracFudged, float zFrac, float yFracOriginal) {
        float d000 = gradDot(h000, xFrac, yFracFudged, zFrac);
        float d100 = gradDot(h100, xFrac - 1.0F, yFracFudged, zFrac);
        float d010 = gradDot(h010, xFrac, yFracFudged - 1.0F, zFrac);
        float d110 = gradDot(h110, xFrac - 1.0F, yFracFudged - 1.0F, zFrac);
        float d001 = gradDot(h001, xFrac, yFracFudged, zFrac - 1.0F);
        float d101 = gradDot(h101, xFrac - 1.0F, yFracFudged, zFrac - 1.0F);
        float d011 = gradDot(h011, xFrac, yFracFudged - 1.0F, zFrac - 1.0F);
        float d111 = gradDot(h111, xFrac - 1.0F, yFracFudged - 1.0F, zFrac - 1.0F);
        float xAlpha = Mth.smoothstep(xFrac);
        float yAlpha = Mth.smoothstep(yFracOriginal);
        float zAlpha = Mth.smoothstep(zFrac);
        return Mth.lerp3(xAlpha, yAlpha, zAlpha, d000, d100, d010, d110, d001, d101, d011, d111);
    }

    public static boolean isClosed(long period) {
        return period > UNBOUNDED_PERIOD;
    }

    private static long wrapCell(long cell, long period) {
        return isClosed(period) ? Math.floorMod(cell, period) : cell;
    }

    private static long nextCell(long wrapped, long period) {
        long next = wrapped + 1L;
        return isClosed(period) && next == period ? 0L : next;
    }

    private static float gradDot(int hash, float x, float y, float z) {
        int[] gradient = PerlinMath.getGradient(hash);
        return gradient[0] * x + gradient[1] * y + gradient[2] * z;
    }

    private PeriodicNoiseSampler() {
    }
}
