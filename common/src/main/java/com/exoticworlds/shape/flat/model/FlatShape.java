package com.exoticworlds.shape.flat.model;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.PeriodicShape;
import com.exoticworlds.core.world.shape.ShapeKind;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.WorldLoopFold;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record FlatShape(WorldLoopBounds bounds, int skewChunks, @Nullable Mirror mirror) implements PeriodicShape {
    private static final String SKEW_CHUNKS_KEY = "skew_chunks";
    private static final String MIRROR_KEY = "mirror";

    private static final int WIRE_ID = 0;

    private static final String REVERSED_LOCAL_INDICES = "its seam reverses the local indices inside a chunk";

    public static final int NO_SKEW = 0;

    public record Mirror(Direction.Axis axis, int lineChunk) {
        private static final String AXIS_KEY = "axis";
        private static final String LINE_CHUNK_KEY = "line_chunk";

        private static final String MIRRORS_Y_ERROR = "A flat identification never mirrors Y";

        private static final int AXIS_X_ID = 0;
        private static final int AXIS_Z_ID = 1;

        private static final Codec<Direction.Axis> AXIS_CODEC = Direction.Axis.CODEC.validate(
                axis -> axis == Direction.Axis.Y
                        ? DataResult.error(() -> MIRRORS_Y_ERROR)
                        : DataResult.success(axis));

        public static final Codec<Mirror> CODEC = RecordCodecBuilder.create(
                instance -> instance.group(
                        AXIS_CODEC.fieldOf(AXIS_KEY).forGetter(Mirror::axis),
                        Codec.INT.fieldOf(LINE_CHUNK_KEY).forGetter(Mirror::lineChunk)
                ).apply(instance, instance.stable(Mirror::new)));

        public static final StreamCodec<ByteBuf, Mirror> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.idMapper(Mirror::axisById, Mirror::idOfAxis), Mirror::axis,
                ByteBufCodecs.VAR_INT, Mirror::lineChunk,
                Mirror::new);

        public Mirror {
            if (axis == Direction.Axis.Y) {
                throw new IllegalArgumentException(MIRRORS_Y_ERROR);
            }
        }

        private static Direction.Axis axisById(int id) {
            return switch (id) {
                case AXIS_X_ID -> Direction.Axis.X;
                case AXIS_Z_ID -> Direction.Axis.Z;
                default -> throw new DecoderException("Not a mirrorable axis id: " + id);
            };
        }

        private static int idOfAxis(Direction.Axis axis) {
            return axis == Direction.Axis.X ? AXIS_X_ID : AXIS_Z_ID;
        }
    }

    public static final Codec<FlatShape> CODEC = RecordCodecBuilder.<Raw>create(
            instance -> instance.group(
                    WorldLoopBounds.MAP_CODEC.forGetter(Raw::bounds),
                    Codec.INT.optionalFieldOf(SKEW_CHUNKS_KEY, NO_SKEW).forGetter(Raw::skewChunks),
                    Mirror.CODEC.optionalFieldOf(MIRROR_KEY).forGetter(Raw::mirror)
            ).apply(instance, Raw::new))
            .flatXmap(Raw::toShape, FlatShape::toRaw);

    public static final StreamCodec<ByteBuf, FlatShape> STREAM_CODEC = StreamCodec.composite(
            WorldLoopBounds.STREAM_CODEC, FlatShape::bounds,
            ByteBufCodecs.VAR_INT, FlatShape::skewChunks,
            ByteBufCodecs.optional(Mirror.STREAM_CODEC), FlatShape::optionalMirror,
            (bounds, skewChunks, mirror) -> new FlatShape(bounds, skewChunks, mirror.orElse(null)));

    public static final ShapeKind<FlatShape> KIND = new ShapeKind<>(FlatShape.class, WIRE_ID, ShapeKind.UNKEYED,
            CODEC, STREAM_CODEC, List.of(WorldLoopFold.class, DeckGroupFold.class));

    private record Raw(WorldLoopBounds bounds, int skewChunks, Optional<Mirror> mirror) {
        private DataResult<FlatShape> toShape() {
            try {
                return DataResult.success(new FlatShape(bounds, skewChunks, mirror.orElse(null)));
            } catch (IllegalArgumentException rejected) {
                return DataResult.error(rejected::getMessage);
            }
        }
    }

    public enum Identification {
        RECTANGLE,
        CYLINDER,
        MOBIUS,
        KLEIN,
        TORUS,
        LATTICE_TORUS
    }

    public FlatShape {
        requireIdentifiable(bounds, skewChunks, mirror);
        if (skewChunks != 0) {
            skewChunks = normalizeSkew(skewChunks, ((AxisBounds.Looped) bounds.x()).getWidthChunks());
        }
    }

    private static void requireIdentifiable(WorldLoopBounds bounds, int skewChunks, @Nullable Mirror mirror) {
        boolean isXLooped = bounds.x() instanceof AxisBounds.Looped;
        boolean isZLooped = bounds.z() instanceof AxisBounds.Looped;

        if (skewChunks != 0 && !(isXLooped && isZLooped)) {
            throw new IllegalArgumentException("A skewed lattice needs both axes looped, got " + bounds);
        }

        if (mirror != null) {
            if (skewChunks != 0) {
                throw new IllegalArgumentException("A skewed mirror is not one of the five flat identifications");
            }

            boolean isGlideAxisLooped = mirror.axis() == Direction.Axis.X ? isZLooped : isXLooped;
            if (!isGlideAxisLooped) {
                throw new IllegalArgumentException("A mirror on " + mirror.axis()
                        + " needs the axis it glides along to loop, got " + bounds);
            }
        }
    }

    public static FlatShape rectangle() {
        return new FlatShape(WorldLoopBounds.UNBOUNDED, NO_SKEW, null);
    }

    public static FlatShape latticeTorus(WorldLoopBounds bounds, int skewChunks) {
        return new FlatShape(bounds, skewChunks, null);
    }

    public static FlatShape unskewed(WorldLoopBounds bounds) {
        return new FlatShape(bounds, NO_SKEW, null);
    }

    public FlatShape scaledDown(int scale) {
        if (scale <= 0) {
            throw new IllegalArgumentException("A scale is positive, got " + scale);
        }

        if (mirror != null) {
            throw new IllegalArgumentException("A mirrored shape has no scaled-down form: " + this);
        }

        if (skewChunks % scale != 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT,
                            "A skew of %d chunks does not divide by the scale %d", skewChunks, scale));
        }

        return latticeTorus(bounds.scaledDown(scale), skewChunks / scale);
    }

    @Override
    public ShapeKind<FlatShape> getKind() {
        return KIND;
    }

    @Override
    public WorldFold createFold(ShapeOptions options) {
        verifyFoldable().getOrThrow(IllegalArgumentException::new);

        return isDecomposedPerAxis()
                ? new WorldLoopFold(bounds, options)
                : new DeckGroupFold(this, options);
    }

    @Override
    public DataResult<ShapeModel> verifyFoldable() {
        return isPreservingLocalIndices()
                ? DataResult.success(this)
                : DataResult.error(() -> "The wrap engine has no fold for " + getIdentification() + " yet: "
                        + REVERSED_LOCAL_INDICES);
    }

    @Override
    public DataResult<ShapeModel> verifyGeneratable() {
        return narrowAxis(bounds.x(), Direction.Axis.X)
                .or(() -> narrowAxis(bounds.z(), Direction.Axis.Z))
                .<DataResult<ShapeModel>>map(reason -> DataResult.error(() -> reason))
                .orElseGet(() -> DataResult.success(this));
    }

    @Override
    public boolean isWrapped() {
        return isLooped(Direction.Axis.X) || isLooped(Direction.Axis.Z);
    }

    @Override
    public boolean canDeriveDimensions() {
        return mirror == null && isWrapped();
    }

    @Override
    public @Nullable ShapeModel deriveDimension(DerivedDimension dimension) {
        return LegacyDerivation.derive(this, dimension.overworldScale(), dimension.coordinateScale());
    }

    @Override
    public List<Integer> getNetherScales() {
        return canDeriveDimensions() ? FlatNetherScales.allowedFor(this) : List.of();
    }

    @Override
    public ShapeReport getReport() {
        return new FlatShapeReport(this);
    }

    @Override
    public boolean isLooped(Direction.Axis axis) {
        return bounds.isLooped(axis);
    }

    @Override
    public int getWidthChunks(Direction.Axis axis) {
        return bounds.getWidthChunks(axis);
    }

    private static Optional<String> narrowAxis(AxisBounds bounds, Direction.Axis axis) {
        if (!(bounds instanceof AxisBounds.Looped looped)
                || looped.getWidthChunks() >= WorldLoopSizes.MIN_WIDTH_CHUNKS) {
            return Optional.empty();
        }

        return Optional.of("A world looping " + WorldLoopSizes.describe(looped.getWidthChunks()) + " on its "
                + axis.getName() + " axis is under the " + WorldLoopSizes.describe(WorldLoopSizes.MIN_WIDTH_CHUNKS)
                + " chunk generation needs, and would crash while generating");
    }

    public Identification getIdentification() {
        boolean isXLooped = bounds.x() instanceof AxisBounds.Looped;
        boolean isZLooped = bounds.z() instanceof AxisBounds.Looped;
        if (!isXLooped && !isZLooped) {
            return Identification.RECTANGLE;
        }

        if (isXLooped && isZLooped) {
            if (mirror != null) {
                return Identification.KLEIN;
            }
            return skewChunks == NO_SKEW ? Identification.TORUS : Identification.LATTICE_TORUS;
        }

        return mirror != null ? Identification.MOBIUS : Identification.CYLINDER;
    }

    public boolean isDecomposedPerAxis() {
        return mirror == null && skewChunks == 0;
    }

    public boolean isPreservingLocalIndices() {
        return mirror == null;
    }

    private Optional<Mirror> optionalMirror() {
        return Optional.ofNullable(mirror);
    }

    private DataResult<Raw> toRaw() {
        return DataResult.success(new Raw(bounds, skewChunks, optionalMirror()));
    }

    private static int normalizeSkew(int skewChunks, int xWidthChunks) {
        int remainder = Math.floorMod(skewChunks, xWidthChunks);
        return 2 * remainder > xWidthChunks ? remainder - xWidthChunks : remainder;
    }
}
