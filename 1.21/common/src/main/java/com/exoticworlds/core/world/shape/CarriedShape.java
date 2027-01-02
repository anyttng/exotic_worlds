package com.exoticworlds.core.world.shape;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.ForeignFrames;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.option.ShapeOptions;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

public final class CarriedShape {
    public static final String WRAPPING_KEY = "wrapping";
    public static final String ID_KEY = "id";
    public static final String NO_KEY_PREFIX = "";

    public static final Codec<ShapeModel> SHAPE_CODEC = ShapeModel.CODEC
            .validate(ShapeModel::verifyFoldable)
            .validate(ShapeModel::verifyGeneratable);

    public static final Codec<CarriedShape> CODEC = mapCodec(NO_KEY_PREFIX).codec();

    private final @Nullable ResourceLocation shapeId;
    private final ShapeModel shape;
    private final ShapeOptions options;
    private final WorldFold fold;

    public CarriedShape(@Nullable ResourceLocation shapeId, ShapeModel shape, ShapeOptions options) {
        this.shapeId = shapeId;
        this.shape = shape;
        this.options = options;
        this.fold = shape.createFold(options);
        shape.verifyGeneratable().getOrThrow(IllegalArgumentException::new);
    }

    public static MapCodec<CarriedShape> mapCodec(String keyPrefix) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf(keyPrefix + ID_KEY).forGetter(CarriedShape::getShapeId),
                SHAPE_CODEC.fieldOf(keyPrefix + WRAPPING_KEY).forGetter(CarriedShape::getShape),
                ShapeOptions.mapCodec(keyPrefix).forGetter(CarriedShape::getOptions)
        ).apply(instance, (Optional<ResourceLocation> shapeId, ShapeModel shape, ShapeOptions options) ->
                new CarriedShape(shapeId.orElse(null), shape, options)));
    }

    public Optional<ResourceLocation> getShapeId() {
        return Optional.ofNullable(this.shapeId);
    }

    public Optional<ResourceLocation> findShapeId() {
        if (this.shapeId != null) {
            return Optional.of(this.shapeId);
        }

        return LegacyShapeIds.recognize(this.shape);
    }

    public ShapeModel getShape() {
        return this.shape;
    }

    public ShapeOptions getOptions() {
        return this.options;
    }

    public WorldFold getFold() {
        return this.fold;
    }

    public WorldFold getFoldBeforeLevel() {
        return ForeignFrames.frameFoldBeforeLevel(this.fold);
    }

    public @Nullable ShapeModel deriveShape(DerivedDimension dimension) {
        return ShapeDerivations.deriveShape(this.shapeId, this.shape, dimension);
    }

    public CarriedShape withShape(ShapeModel shape) {
        return new CarriedShape(this.shapeId, shape, this.options);
    }

    public CarriedShape withOptions(ShapeOptions options) {
        return new CarriedShape(this.shapeId, this.shape, options);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CarriedShape carried
                && Objects.equals(this.shapeId, carried.shapeId)
                && this.shape.equals(carried.shape)
                && this.options.equals(carried.options);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.shapeId, this.shape, this.options);
    }
}
