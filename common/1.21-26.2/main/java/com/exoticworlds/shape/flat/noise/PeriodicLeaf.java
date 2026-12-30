package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.OctaveField;

record PeriodicLeaf(PeriodicLattice lattice) implements OctaveField {
    @Override
    public double sample(double x, double y, double z, double yScale, double yFudge, boolean shouldUseNoiseOrigin) {
        return PeriodicNoiseSampler.sample(this.lattice, x, y, z, yScale, yFudge);
    }
}
