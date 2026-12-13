package com.exoticworlds.compat.c2me;

import java.util.Objects;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.SlotAxes;

import com.ishland.c2me.opts.dfc.common.ast.AstNode;
import com.ishland.c2me.opts.dfc.common.ast.AstTransformer;
import com.ishland.c2me.opts.dfc.common.ast.noise.GenericShiftedNoiseNode;

import net.minecraft.world.level.levelgen.DensityFunction;

public final class C2meFoldedNoiseNode extends GenericShiftedNoiseNode {
    public static final double UNWARPED = 0.0;

    private static final int INPUT_X_CHILD = 0;
    private static final int INPUT_Y_CHILD = 1;
    private static final int INPUT_Z_CHILD = 2;
    private static final int SLOT_X_CHILD = 3;
    private static final int SLOT_Y_CHILD = 4;
    private static final int SLOT_Z_CHILD = 5;
    private static final int CHILD_COUNT = 6;

    // On a warped node the X and Z slots carry the shift; the sampler adds it to the folded block coordinate.
    public final AstNode slotX;
    public final AstNode slotY;
    public final AstNode slotZ;

    public final SlotAxes slotAxes;

    public final double horizontalScale;

    public final double vanillaScale;

    public final double verticalShare;

    public final double warpDivisor;

    public final WorldFold worldFold;

    public C2meFoldedNoiseNode(AstNode inputX, AstNode inputY, AstNode inputZ, DensityFunction.NoiseHolder noise,
            AstNode slotX, AstNode slotY, AstNode slotZ, SlotAxes slotAxes, double horizontalScale,
            double vanillaScale, double verticalShare, double warpDivisor, WorldFold worldFold) {
        super(inputX, inputY, inputZ, noise);
        this.slotX = Objects.requireNonNull(slotX);
        this.slotY = Objects.requireNonNull(slotY);
        this.slotZ = Objects.requireNonNull(slotZ);
        this.slotAxes = Objects.requireNonNull(slotAxes);
        this.horizontalScale = horizontalScale;
        this.vanillaScale = vanillaScale;
        this.verticalShare = verticalShare;
        this.warpDivisor = warpDivisor;
        this.worldFold = Objects.requireNonNull(worldFold);
    }

    public boolean isWarped() {
        return this.warpDivisor != UNWARPED;
    }

    @Override
    public AstNode[] getChildren() {
        AstNode[] children = new AstNode[CHILD_COUNT];
        children[INPUT_X_CHILD] = this.inputX;
        children[INPUT_Y_CHILD] = this.inputY;
        children[INPUT_Z_CHILD] = this.inputZ;
        children[SLOT_X_CHILD] = this.slotX;
        children[SLOT_Y_CHILD] = this.slotY;
        children[SLOT_Z_CHILD] = this.slotZ;
        return children;
    }

    @Override
    public AstNode transform(AstTransformer transformer) {
        return C2meAstNodes.transformChildren(this, transformer, this::withChildren);
    }

    private C2meFoldedNoiseNode withChildren(AstNode[] children) {
        return new C2meFoldedNoiseNode(children[INPUT_X_CHILD], children[INPUT_Y_CHILD], children[INPUT_Z_CHILD],
                this.noise, children[SLOT_X_CHILD], children[SLOT_Y_CHILD], children[SLOT_Z_CHILD], this.slotAxes,
                this.horizontalScale, this.vanillaScale, this.verticalShare, this.warpDivisor, this.worldFold);
    }

    @Override
    public boolean equals(Object o) {
        if (!super.equals(o)) {
            return false;
        }

        C2meFoldedNoiseNode that = (C2meFoldedNoiseNode) o;
        return hasSameFields(that)
                && this.slotX.equals(that.slotX)
                && this.slotY.equals(that.slotY)
                && this.slotZ.equals(that.slotZ);
    }

    @Override
    public int hashCode() {
        int result = super.hashCode();
        result = 31 * result + this.slotX.hashCode();
        result = 31 * result + this.slotY.hashCode();
        result = 31 * result + this.slotZ.hashCode();
        return fieldHash(result);
    }

    @Override
    public boolean relaxedEquals(AstNode o) {
        if (!super.relaxedEquals(o)) {
            return false;
        }

        C2meFoldedNoiseNode that = (C2meFoldedNoiseNode) o;
        return hasSameFields(that)
                && this.slotX.relaxedEquals(that.slotX)
                && this.slotY.relaxedEquals(that.slotY)
                && this.slotZ.relaxedEquals(that.slotZ);
    }

    @Override
    public int relaxedHashCode() {
        int result = super.relaxedHashCode();
        result = 31 * result + this.slotX.relaxedHashCode();
        result = 31 * result + this.slotY.relaxedHashCode();
        result = 31 * result + this.slotZ.relaxedHashCode();
        return fieldHash(result);
    }

    private boolean hasSameFields(C2meFoldedNoiseNode that) {
        return Double.compare(this.horizontalScale, that.horizontalScale) == 0
                && Double.compare(this.vanillaScale, that.vanillaScale) == 0
                && Double.compare(this.verticalShare, that.verticalShare) == 0
                && Double.compare(this.warpDivisor, that.warpDivisor) == 0
                && this.worldFold == that.worldFold
                && this.slotAxes.equals(that.slotAxes);
    }

    private int fieldHash(int seed) {
        int result = 31 * seed + this.slotAxes.hashCode();
        result = 31 * result + Double.hashCode(this.horizontalScale);
        result = 31 * result + Double.hashCode(this.vanillaScale);
        result = 31 * result + Double.hashCode(this.verticalShare);
        result = 31 * result + Double.hashCode(this.warpDivisor);
        return 31 * result + System.identityHashCode(this.worldFold);
    }
}
