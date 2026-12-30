package com.exoticworlds.shape.cuboid.noise;

import java.util.ArrayList;
import java.util.List;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.engine.noise.BoxDivisors;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.OctaveField;
import com.exoticworlds.engine.noise.PerlinMath;
import com.exoticworlds.engine.noise.cuboid.CuboidAskingFace;
import com.exoticworlds.engine.noise.cuboid.CuboidCrossings.Crossing;
import com.exoticworlds.engine.noise.cuboid.CuboidLattice;
import com.exoticworlds.engine.noise.cuboid.CuboidNoiseSampler;
import com.exoticworlds.engine.noise.cuboid.CuboidNoiseSampler.Part;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

public final class CuboidOctaves implements NoiseField, OctaveField {
    private static final double WARP_Y = 0.0;

    private static final double NO_Y_SCALE = 0.0;

    private static final double UNIT = 1.0;

    private final List<CuboidFace> faces;

    private final CuboidAskingFace asking;

    private final CuboidLattice[] lattices;

    private final double[] frequencies;

    private final double[] amplitudes;

    private CuboidOctaves(CuboidAtlas atlas, CuboidLattice[] lattices, double[] frequencies, double[] amplitudes) {
        this.faces = atlas.faces();
        this.asking = CuboidAskingFace.of(atlas);
        this.lattices = lattices;
        this.frequencies = frequencies;
        this.amplitudes = amplitudes;
    }

    private record Layer(ImprovedNoise leaf, double frequency, double amplitude) {
    }

    public static CuboidOctaves compile(CuboidAtlas atlas, double scale, BoxDivisors divisors, NormalNoise noise) {
        List<Layer> layers = new ArrayList<>();
        addLayers(layers, noise.first, UNIT, noise.valueFactor);
        addLayers(layers, noise.second, NoiseConstants.SECOND_LAYER_DETUNE, noise.valueFactor);
        return compile(atlas, scale, divisors, layers);
    }

    public static CuboidOctaves compile(CuboidAtlas atlas, double scale, BoxDivisors divisors, PerlinNoise noise) {
        List<Layer> layers = new ArrayList<>();
        addLayers(layers, noise, UNIT, UNIT);
        return compile(atlas, scale, divisors, layers);
    }

    public static CuboidOctaves compile(CuboidAtlas atlas, double scale, BoxDivisors divisors, ImprovedNoise leaf) {
        return compile(atlas, scale, divisors, List.of(new Layer(leaf, UNIT, UNIT)));
    }

    private static void addLayers(List<Layer> layers, PerlinNoise noise, double frequencyFactor,
            double valueFactor) {
        int octaves = noise.amplitudes.size();
        double frequency = noise.lowestFreqInputFactor;
        double amplitude = noise.lowestFreqValueFactor;
        for (int i = 0; i < octaves; i++) {
            ImprovedNoise leaf = noise.getOctaveNoise(octaves - 1 - i);
            if (leaf != null) {
                layers.add(new Layer(leaf, frequency * frequencyFactor,
                        noise.amplitudes.getDouble(i) * amplitude * valueFactor));
            }

            frequency *= 2.0;
            amplitude /= 2.0;
        }
    }

    private static CuboidOctaves compile(CuboidAtlas atlas, double scale, BoxDivisors divisors, List<Layer> layers) {
        CuboidLattice[] lattices = new CuboidLattice[layers.size()];
        double[] frequencies = new double[lattices.length];
        double[] amplitudes = new double[lattices.length];
        for (int i = 0; i < lattices.length; i++) {
            Layer layer = layers.get(i);
            lattices[i] = CuboidLattice.of(layer.leaf().p, layer.leaf().yo, PerlinMath.NO_FUDGE, atlas,
                    scale * layer.frequency(), divisors);
            frequencies[i] = layer.frequency();
            amplitudes[i] = layer.amplitude();
        }

        return new CuboidOctaves(atlas, lattices, frequencies, amplitudes);
    }

    @Override
    public double sample(Context context, double x, double y, double z) {
        return sample(x, y, z);
    }

    @Override
    public double sampleWarped(Context context, int blockX, double y, int blockZ, double shiftX, double shiftZ,
            double warpDivisor) {
        return sample(blockX, y, blockZ);
    }

    public double sample(double x, double y, double z) {
        return sampleFlat(Part.VALUE, x, y, z, NO_Y_SCALE, NO_Y_SCALE, false);
    }

    @Override
    public double sample(double x, double y, double z, double yScale, double yFudge, boolean shouldUseNoiseOrigin) {
        return sampleFlat(Part.VALUE, x, y, z, yScale, yFudge, shouldUseNoiseOrigin);
    }

    public double sampleSecond(double x, double y, double z) {
        return sampleFlat(Part.SECOND_VALUE, x, y, z, NO_Y_SCALE, NO_Y_SCALE, false);
    }

    public double sampleOnFace(int atlasFace, double localX, double y, double localZ) {
        return sample(Part.VALUE, atlasFace, localX, y, localZ, NO_Y_SCALE, NO_Y_SCALE, false);
    }

    double warpX(int atlasFace, double localX, double localZ) {
        return sample(Part.WARP_X, atlasFace, localX, WARP_Y, localZ, NO_Y_SCALE, NO_Y_SCALE, false);
    }

    double warpZ(int atlasFace, double localX, double localZ) {
        return sample(Part.WARP_Z, atlasFace, localX, WARP_Y, localZ, NO_Y_SCALE, NO_Y_SCALE, false);
    }

    private double sampleFlat(Part part, double x, double y, double z, double yScale, double yFudge,
            boolean shouldUseNoiseOrigin) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        int atlasFace = this.asking.faceAt(blockX, blockZ);
        if (atlasFace == CuboidAskingFace.NO_FACE) {
            Crossing crossing = this.asking.crossingOf(blockX, blockZ);
            return sample(part, crossing.face(), this.asking.localX(crossing, x, z), y,
                    this.asking.localZ(crossing, x, z), yScale, yFudge, shouldUseNoiseOrigin);
        }

        CuboidFace face = this.faces.get(atlasFace);
        return sample(part, atlasFace, x - face.minBlockX(), y, z - face.minBlockZ(), yScale, yFudge,
                shouldUseNoiseOrigin);
    }

    private double sample(Part part, int atlasFace, double localX, double y, double localZ, double yScale,
            double yFudge, boolean shouldUseNoiseOrigin) {
        double value = 0.0;
        for (int i = 0; i < this.lattices.length; i++) {
            double frequency = this.frequencies[i];
            double octaveY = shouldUseNoiseOrigin ? -this.lattices[i].yOffset() : PerlinNoise.wrap(y * frequency);
            value += this.amplitudes[i] * CuboidNoiseSampler.sample(part, this.lattices[i], atlasFace, localX,
                    octaveY, localZ, yScale * frequency, yFudge * frequency);
        }

        return value;
    }
}
