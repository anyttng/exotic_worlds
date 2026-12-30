package com.exoticworlds.shape.feature.compactbiomes;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ClimateCompressionCache;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.feature.compactbiomes.ClimateCompression.Resolved;

import it.unimi.dsi.fastutil.doubles.DoubleList;

final class ClimateCompressionCacheFixture {
    interface Factors {
        DoubleList at(WorldFold fold, double baseScale, double verticalShare);
    }

    static final class Storing implements ClimateCompressionCache {
        private final Factors factors;
        private @Nullable Resolved resolved;
        int stores;

        Storing(Factors factors) {
            this.factors = factors;
        }

        @Override
        public @Nullable Resolved exotic_worlds$getClimateCompression() {
            return this.resolved;
        }

        @Override
        public void exotic_worlds$setClimateCompression(Resolved resolved) {
            this.resolved = resolved;
            this.stores++;
        }

        @Override
        public DoubleList exotic_worlds$octaveFactorsAt(WorldFold fold, double baseScale, double verticalShare) {
            return this.factors.at(fold, baseScale, verticalShare);
        }
    }

    private ClimateCompressionCacheFixture() {
    }
}
