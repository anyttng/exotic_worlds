package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.OctaveField;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

@Mixin(ImprovedNoise.class)
public class ImprovedNoiseMixin {
    @Unique
    private final ContextKeyedCache<OctaveField> exotic_worlds$fields = new ContextKeyedCache<>();

    @WrapMethod(method = "noise(DDDDD)D")
    private double exotic_worlds$periodicNoise(double x, double y, double z, double yScale, double yFudge, Operation<Double> original) {
        Context context = GenerationFoldContext.wrappedContext();
        if (context == null) {
            return original.call(x, y, z, yScale, yFudge);
        }

        WorldFold fold = context.getFold();
        OctaveField field = this.exotic_worlds$fields.find(fold, context);
        if (field == null) {
            field = this.exotic_worlds$fields.put(fold, context,
                    ShapeMechanics.of(fold).getNoise().compileLeaf(context, (ImprovedNoise) (Object) this));
        }

        return field.sample(x, y, z, yScale, yFudge, false);
    }
}
