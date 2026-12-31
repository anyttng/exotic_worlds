package com.exoticworlds.compat.worldgen.terraforged;

import java.lang.ref.WeakReference;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.worldgen.LapCells;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.DoubleStack;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;

public final class RtfLap {
    public static final double OPEN = 0.0;

    public static final int NO_PERIOD = 0;

    public static final double NO_SKEW = 0.0;

    public static final int NO_SKEW_CELLS = 0;

    private static final int TORUS_FLOOR_CELLS = 2;

    private static final int CYLINDER_FLOOR_CELLS = 1;

    private static final double TWO_PI = Math.PI * 2.0;

    private static final double WHOLE_CELL = 1.0;

    public static final float UNSHEARED = 0.0F;

    private static volatile boolean isActive;

    private static WeakReference<@Nullable Object> followed = new WeakReference<>(null);

    private static final ThreadLocal<Frame> FRAME = ThreadLocal.withInitial(Frame::new);

    public static void activate() {
        isActive = true;
    }

    public static synchronized void follow(Object server, boolean isLooped) {
        if (followed.get() != server) {
            followed = new WeakReference<>(server);
            isActive = false;
        }

        if (isLooped) {
            isActive = true;
        }
    }

    public static boolean isActive() {
        return isActive;
    }

    public static Frame getFrame() {
        return FRAME.get();
    }

    public static @Nullable Frame getBoundFrame() {
        if (!isActive) {
            return null;
        }

        Frame frame = FRAME.get();
        frame.followGeneration();
        return frame.isBound() ? frame : null;
    }

    public static float snapped(Direction.Axis axis, float frequency) {
        Frame frame = getBoundFrame();
        return frame == null ? frequency : frame.snappedFrequency(axis, frequency);
    }

    public static final class Frame {
        private double xLap = OPEN;
        private double zLap = OPEN;
        private double skew = NO_SKEW;
        private double entrySkew = NO_SKEW;
        private boolean isTorus;
        private int xPeriod = NO_PERIOD;
        private int zPeriod = NO_PERIOD;
        private int skewCells = NO_SKEW_CELLS;
        private float xScale;
        private float zScale;
        private double compression = ClimateScaleCompression.NO_COMPRESSION;
        private final DoubleStack saved = new DoubleStack();
        private final Scope scope = new Scope();
        private @Nullable WorldFold followed;

        public boolean isBound() {
            return this.xLap != OPEN || this.zLap != OPEN;
        }

        public double lap(Direction.Axis axis) {
            return axis == Direction.Axis.X ? this.xLap : this.zLap;
        }

        public double getSkew() {
            return this.skew;
        }

        public double getEntrySkew() {
            return this.entrySkew;
        }

        public Scope bind(WorldFold fold) {
            push();
            seat(fold);
            return this.scope;
        }

        void followGeneration() {
            if (!this.saved.isEmpty()) {
                return;
            }

            WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
            if (fold != this.followed) {
                this.followed = fold;
                seat(fold);
            }
        }

        private void seat(@Nullable WorldFold fold) {
            PeriodicFold periodic = PeriodicFold.of(fold);
            TranslationLattice lattice = periodic == null ? null : periodic.getBlockLattice();
            this.xLap = lattice == null ? OPEN : lapOf(lattice.getX());
            this.zLap = lattice == null ? OPEN : lapOf(lattice.getZ());
            this.skew = lattice == null ? NO_SKEW : lattice.getSkew();
            this.entrySkew = this.skew;
            this.isTorus = this.xLap != OPEN && this.zLap != OPEN;
            this.xPeriod = NO_PERIOD;
            this.zPeriod = NO_PERIOD;
            this.skewCells = NO_SKEW_CELLS;
            this.compression = ClimateScaleCompression.NO_COMPRESSION;
        }

        public double getCompression() {
            return this.compression;
        }

        public Scope compress(double factor) {
            push();
            this.xLap *= factor;
            this.zLap *= factor;
            this.skew *= factor;
            this.entrySkew *= factor;
            this.compression = factor;
            return this.scope;
        }

        public Scope expand() {
            push();
            this.xLap /= this.compression;
            this.zLap /= this.compression;
            this.skew /= this.compression;
            this.entrySkew /= this.compression;
            this.compression = ClimateScaleCompression.NO_COMPRESSION;
            return this.scope;
        }

        public Scope scale(double xScale, double zScale) {
            push();
            this.xLap *= xScale;
            this.zLap *= zScale;
            this.skew *= xScale;
            this.entrySkew *= xScale;
            return this.scope;
        }

        public Scope open() {
            push();
            this.xLap = OPEN;
            this.zLap = OPEN;
            this.skew = NO_SKEW;
            this.entrySkew = NO_SKEW;
            this.xPeriod = NO_PERIOD;
            this.zPeriod = NO_PERIOD;
            this.skewCells = NO_SKEW_CELLS;
            return this.scope;
        }

        public Scope unperiodic() {
            push();
            this.xPeriod = NO_PERIOD;
            this.zPeriod = NO_PERIOD;
            this.skewCells = NO_SKEW_CELLS;
            return this.scope;
        }

        // The scales are read back at once, before anything the lattice samples can open an octave of its own.
        public Scope octave(double frequency) {
            int xCells = cells(Direction.Axis.X, frequency);
            int zCells = cells(Direction.Axis.Z, frequency);
            this.xScale = snappedScale(Direction.Axis.X, frequency);
            this.zScale = snappedScale(Direction.Axis.Z, frequency);
            int wholeCells = (int) Math.round(this.skew * this.xScale);
            push();
            this.xPeriod = xCells;
            this.zPeriod = zCells;
            this.skewCells = wholeCells;
            this.entrySkew = this.skew;
            this.skew = wholeCells == NO_SKEW_CELLS ? NO_SKEW : wholeCells / (double) this.xScale;
            return this.scope;
        }

        public float getXScale() {
            return this.xScale;
        }

        public float getZScale() {
            return this.zScale;
        }

        public int cells(Direction.Axis axis, double frequency) {
            return cellsOver(lap(axis), frequency, this.isTorus ? TORUS_FLOOR_CELLS : CYLINDER_FLOOR_CELLS);
        }

        public float snappedFrequency(Direction.Axis axis, float frequency) {
            return snappedScale(axis, frequency);
        }

        private float snappedScale(Direction.Axis axis, double frequency) {
            Direction.Axis snapping = snapping(axis);
            double lap = lap(snapping);
            return lap == OPEN ? (float) frequency : (float) (cells(snapping, frequency) / lap);
        }

        public double cellRatio(Direction.Axis axis, double frequency) {
            Direction.Axis snapping = snapping(axis);
            double lap = lap(snapping);
            return lap == OPEN ? WHOLE_CELL : lap * frequency / cells(snapping, frequency);
        }

        public float snappedAngular(Direction.Axis axis, float frequency) {
            double lap = lap(snapping(axis));
            if (lap == OPEN) {
                return frequency;
            }

            int turns = cellsOver(lap, frequency / TWO_PI, CYLINDER_FLOOR_CELLS);
            return (float) (turns * TWO_PI / lap);
        }

        public float angularShear(float angularX) {
            if (this.skew == NO_SKEW) {
                return UNSHEARED;
            }

            double phase = angularX * this.skew;
            return (float) ((TWO_PI * Math.rint(phase / TWO_PI) - phase) / this.zLap);
        }

        public int foldX(int cellX, int cellZ) {
            if (this.xPeriod == NO_PERIOD) {
                return cellX;
            }

            int laps = this.skewCells == NO_SKEW_CELLS || this.zPeriod == NO_PERIOD
                    ? 0
                    : Math.floorDiv(cellZ, this.zPeriod);
            return Math.floorMod(cellX - laps * this.skewCells, this.xPeriod);
        }

        public int foldZ(int cellZ) {
            return this.zPeriod == NO_PERIOD ? cellZ : Math.floorMod(cellZ, this.zPeriod);
        }

        // The fork floors a negative lattice coordinate away from zero, so whole laps move every coordinate onto one side.
        public float shiftX(float x, float z) {
            return wrapX(this.skew == NO_SKEW ? x : x - zLaps(z) * this.skew);
        }

        public float shiftZ(float z) {
            return this.zLap == OPEN ? z : (float) (z - this.zLap * Math.floor(z / this.zLap));
        }

        public float latticeX(float x, float z) {
            if (this.entrySkew == NO_SKEW && !isSheared()) {
                return wrapX(x);
            }

            double laps = zLaps(z);
            return wrapX(x - laps * this.entrySkew
                    + (this.skew - this.entrySkew) * (z - laps * this.zLap) / this.zLap);
        }

        public float latticeU(float x, float z) {
            return latticeX(x, z) * this.xScale;
        }

        public float latticeV(float z) {
            return shiftZ(z) * this.zScale;
        }

        public boolean isSheared() {
            return this.skew != this.entrySkew;
        }

        public float outerX(float x, float z) {
            return isSheared() ? (float) (x - (this.skew - this.entrySkew) * z / this.zLap) : x;
        }

        public double seatX(double x, double z, double anchorX, double anchorZ) {
            double seated = x + zLapsToward(z, anchorZ) * this.skew;
            return this.xLap == OPEN ? seated : seated + this.xLap * Math.rint((anchorX - seated) / this.xLap);
        }

        public double seatZ(double z, double anchorZ) {
            return z + zLapsToward(z, anchorZ) * this.zLap;
        }

        private Direction.Axis snapping(Direction.Axis axis) {
            Direction.Axis across = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            return lap(axis) == OPEN && lap(across) != OPEN ? across : axis;
        }

        private double zLaps(double z) {
            return this.zLap == OPEN ? 0.0 : Math.floor(z / this.zLap);
        }

        private double zLapsToward(double z, double anchorZ) {
            return this.zLap == OPEN ? 0.0 : Math.rint((anchorZ - z) / this.zLap);
        }

        private float wrapX(double x) {
            return this.xLap == OPEN ? (float) x : (float) (x - this.xLap * Math.floor(x / this.xLap));
        }

        private void push() {
            this.saved.push(this.xLap);
            this.saved.push(this.zLap);
            this.saved.push(this.skew);
            this.saved.push(this.entrySkew);
            this.saved.push(this.isTorus ? 1.0 : 0.0);
            this.saved.push(this.xPeriod);
            this.saved.push(this.zPeriod);
            this.saved.push(this.skewCells);
            this.saved.push(this.compression);
        }

        private void pop() {
            this.compression = this.saved.pop();
            this.skewCells = (int) this.saved.pop();
            this.zPeriod = (int) this.saved.pop();
            this.xPeriod = (int) this.saved.pop();
            this.isTorus = this.saved.pop() != 0.0;
            this.entrySkew = this.saved.pop();
            this.skew = this.saved.pop();
            this.zLap = this.saved.pop();
            this.xLap = this.saved.pop();
        }

        public final class Scope implements AutoCloseable {
            private Scope() {
            }

            @Override
            public void close() {
                pop();
            }
        }
    }

    public static int wrapLatticeX(int x, int z) {
        return isActive ? FRAME.get().foldX(x, z) : x;
    }

    public static int wrapLatticeZ(int z) {
        return isActive ? FRAME.get().foldZ(z) : z;
    }

    static int cellsOver(double lap, double frequency, boolean isTorus) {
        return cellsOver(lap, frequency, isTorus ? TORUS_FLOOR_CELLS : CYLINDER_FLOOR_CELLS);
    }

    static int cellsOver(double lap, double frequency, int floorCells) {
        if (lap == OPEN) {
            return NO_PERIOD;
        }

        return Math.toIntExact(LapCells.whole(lap * Math.abs(frequency), floorCells));
    }

    private static double lapOf(WrapDomain domain) {
        return domain.isLooped() ? domain.domainLength : OPEN;
    }

    private RtfLap() {
    }
}
