package com.exoticworlds.compat.c2me;

import org.objectweb.asm.Type;
import org.objectweb.asm.commons.InstructionAdapter;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.SlotAxes;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeEmitter;
import com.ishland.c2me.opts.dfc.common.gen.jvm.BytecodeGen;
import com.ishland.c2me.opts.dfc.common.gen.jvm.util.DfcObjectCache;
import com.ishland.c2me.opts.dfc.common.gen.meta.ValuesMethodDefF64;

import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

public final class C2meFoldedNoiseEmitter implements BytecodeEmitter<C2meFoldedNoiseNode> {
    public static final C2meFoldedNoiseEmitter INSTANCE = new C2meFoldedNoiseEmitter();

    private static final String SAMPLE_CLASS = Type.getInternalName(ContextScaledNoise.class);
    private static final String FOLD_DESC = Type.getDescriptor(WorldFold.class);
    private static final String SLOT_AXES_DESC = Type.getDescriptor(SlotAxes.class);
    private static final String NOISE_HOLDER_DESC = Type.getDescriptor(NoiseHolder.class);
    private static final Type DOUBLE_ARRAY_TYPE = Type.getType(double[].class);
    private static final Type INT_ARRAY_TYPE = Type.getType(int[].class);
    private static final Type OBJECT_CACHE_TYPE = Type.getType(DfcObjectCache.class);

    private static final String SAMPLE_METHOD = "sampleWrapped";
    private static final String SAMPLE_DESC = Type.getMethodDescriptor(
            Type.DOUBLE_TYPE,
            Type.getType(WorldFold.class),
            Type.getType(SlotAxes.class),
            Type.getType(NoiseHolder.class),
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE);

    private static final String WARPED_SAMPLE_METHOD = "sampleWrappedWarped";
    private static final String WARPED_SAMPLE_DESC = Type.getMethodDescriptor(
            Type.DOUBLE_TYPE,
            Type.getType(WorldFold.class),
            Type.getType(NoiseHolder.class),
            Type.INT_TYPE,
            Type.DOUBLE_TYPE,
            Type.INT_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE);

    private static final String LOOP_CLASS = Type.getInternalName(C2meFoldedNoiseLoop.class);

    private static final String FILL_METHOD = "fill";
    private static final String FILL_DESC = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(WorldFold.class),
            Type.getType(SlotAxes.class),
            Type.getType(NoiseHolder.class),
            DOUBLE_ARRAY_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE);

    private static final String WARPED_FILL_METHOD = "fillWarped";
    private static final String WARPED_FILL_DESC = Type.getMethodDescriptor(
            Type.VOID_TYPE,
            Type.getType(WorldFold.class),
            Type.getType(NoiseHolder.class),
            DOUBLE_ARRAY_TYPE,
            INT_ARRAY_TYPE,
            INT_ARRAY_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            DOUBLE_ARRAY_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE,
            Type.DOUBLE_TYPE);

    private static final String OBJECT_CACHE_CLASS = OBJECT_CACHE_TYPE.getInternalName();
    private static final String BORROW_METHOD = "getDoubleArray";
    private static final String BORROW_DESC = Type.getMethodDescriptor(DOUBLE_ARRAY_TYPE, Type.INT_TYPE,
            Type.BOOLEAN_TYPE);
    private static final String RECYCLE_METHOD = "recycle";
    private static final String RECYCLE_DESC = Type.getMethodDescriptor(Type.VOID_TYPE, DOUBLE_ARRAY_TYPE);
    private static final boolean IS_BORROWED_BUFFER_ZEROED = false;
    private static final String BUFFER_NAME = "foldedSlot";

    private static final int THIS_LOCAL = 0;
    private static final int SINGLE_X_ARGUMENT = 0;
    private static final int SINGLE_Z_ARGUMENT = 2;
    private static final int MULTI_RESULT_ARGUMENT = 0;
    private static final int MULTI_X_ARGUMENT = 1;
    private static final int MULTI_Z_ARGUMENT = 3;

    private static final Type[] SINGLE_ARGUMENTS = Type.getArgumentTypes(BytecodeGen.Context.SINGLE_DESC_F64);
    private static final Type[] MULTI_ARGUMENTS = Type.getArgumentTypes(BytecodeGen.Context.MULTI_DESC_F64);
    private static final int SINGLE_X_LOCAL = localOf(SINGLE_ARGUMENTS, SINGLE_X_ARGUMENT, Type.INT_TYPE);
    private static final int SINGLE_Z_LOCAL = localOf(SINGLE_ARGUMENTS, SINGLE_Z_ARGUMENT, Type.INT_TYPE);
    private static final int RESULT_LOCAL = localOf(MULTI_ARGUMENTS, MULTI_RESULT_ARGUMENT, DOUBLE_ARRAY_TYPE);
    private static final int MULTI_X_LOCAL = localOf(MULTI_ARGUMENTS, MULTI_X_ARGUMENT, INT_ARRAY_TYPE);
    private static final int MULTI_Z_LOCAL = localOf(MULTI_ARGUMENTS, MULTI_Z_ARGUMENT, INT_ARRAY_TYPE);
    private static final int OBJECT_CACHE_LOCAL = localOf(MULTI_ARGUMENTS, MULTI_ARGUMENTS.length - 1,
            OBJECT_CACHE_TYPE);

    private static final int NO_BUFFER = -1;
    private static final double UNREAD_CONSTANT = 0.0;

    private record SlotInput(ValuesMethodDefF64 method, int bufferLocal) {
        boolean hasBuffer() {
            return this.bufferLocal != NO_BUFFER;
        }

        boolean isBorrowed() {
            return hasBuffer() && this.bufferLocal != RESULT_LOCAL;
        }
    }

    private C2meFoldedNoiseEmitter() {
    }

    @Override
    public void doBytecodeGenSingle(C2meFoldedNoiseNode node, BytecodeGen.Context context, InstructionAdapter m,
            BytecodeGen.Context.LocalVarConsumer localVarConsumer) {
        String noiseField = context.newField(NoiseHolder.class, node.noise);
        String foldField = context.newField(WorldFold.class, node.worldFold);
        ValuesMethodDefF64 slotXMethod = context.newSingleMethodF64(node.slotX);
        ValuesMethodDefF64 slotYMethod = context.newSingleMethodF64(node.slotY);
        ValuesMethodDefF64 slotZMethod = context.newSingleMethodF64(node.slotZ);

        loadField(m, context, foldField, FOLD_DESC);
        if (node.isWarped()) {
            loadField(m, context, noiseField, NOISE_HOLDER_DESC);
            m.load(SINGLE_X_LOCAL, Type.INT_TYPE);
            context.callDelegateSingle(m, slotYMethod);
            m.load(SINGLE_Z_LOCAL, Type.INT_TYPE);
            context.callDelegateSingle(m, slotXMethod);
            context.callDelegateSingle(m, slotZMethod);
            m.dconst(node.warpDivisor);
            loadScales(m, node);
            m.invokestatic(SAMPLE_CLASS, WARPED_SAMPLE_METHOD, WARPED_SAMPLE_DESC, false);
        } else {
            loadField(m, context, context.newField(SlotAxes.class, node.slotAxes), SLOT_AXES_DESC);
            loadField(m, context, noiseField, NOISE_HOLDER_DESC);
            context.callDelegateSingle(m, slotXMethod);
            context.callDelegateSingle(m, slotYMethod);
            context.callDelegateSingle(m, slotZMethod);
            loadScales(m, node);
            m.invokestatic(SAMPLE_CLASS, SAMPLE_METHOD, SAMPLE_DESC, false);
        }

        m.areturn(Type.DOUBLE_TYPE);
    }

    @Override
    public void doBytecodeGenMulti(C2meFoldedNoiseNode node, BytecodeGen.Context context, InstructionAdapter m,
            BytecodeGen.Context.LocalVarConsumer localVarConsumer) {
        String noiseField = context.newField(NoiseHolder.class, node.noise);
        String foldField = context.newField(WorldFold.class, node.worldFold);
        SlotInput[] inputs = slotInputs(m, localVarConsumer, context.newMultiMethodF64(node.slotX),
                context.newMultiMethodF64(node.slotY), context.newMultiMethodF64(node.slotZ));
        for (SlotInput input : inputs) {
            if (input.hasBuffer()) {
                context.callDelegateMulti(m, input.method(), input.bufferLocal());
            }
        }

        loadField(m, context, foldField, FOLD_DESC);
        if (!node.isWarped()) {
            loadField(m, context, context.newField(SlotAxes.class, node.slotAxes), SLOT_AXES_DESC);
        }

        loadField(m, context, noiseField, NOISE_HOLDER_DESC);
        m.load(RESULT_LOCAL, InstructionAdapter.OBJECT_TYPE);
        if (node.isWarped()) {
            m.load(MULTI_X_LOCAL, InstructionAdapter.OBJECT_TYPE);
            m.load(MULTI_Z_LOCAL, InstructionAdapter.OBJECT_TYPE);
        }

        for (SlotInput input : inputs) {
            loadSlotInput(m, input);
        }

        if (node.isWarped()) {
            m.dconst(node.warpDivisor);
            loadScales(m, node);
            m.invokestatic(LOOP_CLASS, WARPED_FILL_METHOD, WARPED_FILL_DESC, false);
        } else {
            loadScales(m, node);
            m.invokestatic(LOOP_CLASS, FILL_METHOD, FILL_DESC, false);
        }

        for (SlotInput input : inputs) {
            if (input.isBorrowed()) {
                m.load(OBJECT_CACHE_LOCAL, InstructionAdapter.OBJECT_TYPE);
                m.load(input.bufferLocal(), InstructionAdapter.OBJECT_TYPE);
                m.invokeinterface(OBJECT_CACHE_CLASS, RECYCLE_METHOD, RECYCLE_DESC);
            }
        }

        m.areturn(Type.VOID_TYPE);
    }

    private static SlotInput[] slotInputs(InstructionAdapter m, BytecodeGen.Context.LocalVarConsumer localVarConsumer,
            ValuesMethodDefF64... methods) {
        SlotInput[] inputs = new SlotInput[methods.length];
        boolean isResultTaken = false;
        for (int slot = 0; slot < methods.length; slot++) {
            ValuesMethodDefF64 method = methods[slot];
            if (method.isConst()) {
                inputs[slot] = new SlotInput(method, NO_BUFFER);
            } else if (!isResultTaken) {
                inputs[slot] = new SlotInput(method, RESULT_LOCAL);
                isResultTaken = true;
            } else {
                inputs[slot] = new SlotInput(method, borrowBuffer(m, localVarConsumer, slot));
            }
        }

        return inputs;
    }

    private static int borrowBuffer(InstructionAdapter m, BytecodeGen.Context.LocalVarConsumer localVarConsumer,
            int slot) {
        int local = localVarConsumer.createLocalVariable(BUFFER_NAME + slot, DOUBLE_ARRAY_TYPE.getDescriptor());
        m.load(OBJECT_CACHE_LOCAL, InstructionAdapter.OBJECT_TYPE);
        m.load(RESULT_LOCAL, InstructionAdapter.OBJECT_TYPE);
        m.arraylength();
        m.iconst(IS_BORROWED_BUFFER_ZEROED ? 1 : 0);
        m.invokeinterface(OBJECT_CACHE_CLASS, BORROW_METHOD, BORROW_DESC);
        m.store(local, InstructionAdapter.OBJECT_TYPE);
        return local;
    }

    private static void loadSlotInput(InstructionAdapter m, SlotInput input) {
        if (input.hasBuffer()) {
            m.load(input.bufferLocal(), InstructionAdapter.OBJECT_TYPE);
            m.dconst(UNREAD_CONSTANT);
        } else {
            m.aconst(null);
            m.dconst(input.method().constValue());
        }
    }

    private static void loadField(InstructionAdapter m, BytecodeGen.Context context, String field, String desc) {
        m.load(THIS_LOCAL, InstructionAdapter.OBJECT_TYPE);
        m.getfield(context.className, field, desc);
    }

    private static void loadScales(InstructionAdapter m, C2meFoldedNoiseNode node) {
        m.dconst(node.horizontalScale);
        m.dconst(node.vanillaScale);
        m.dconst(node.verticalShare);
    }

    private static int localOf(Type[] arguments, int argument, Type expected) {
        if (!arguments[argument].equals(expected)) {
            throw new IllegalStateException("[ew/c2me-compat] dfc_emitter argument " + argument + " is "
                    + arguments[argument] + ", not " + expected + "; C2ME changed the compiled method layout");
        }

        int local = THIS_LOCAL + 1;
        for (int before = 0; before < argument; before++) {
            local += arguments[before].getSize();
        }

        return local;
    }
}
