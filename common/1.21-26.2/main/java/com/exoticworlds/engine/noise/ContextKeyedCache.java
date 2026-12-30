package com.exoticworlds.engine.noise;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

public final class ContextKeyedCache<T> {
    static final int CAPACITY = 8;

    private static final Entry<?>[] EMPTY = new Entry<?>[0];

    private record Entry<T>(WorldFold fold, SlotAxes axes, double scale, double verticalShare, double xDivisor,
            double zDivisor, BoxDivisors boxDivisors, T value) {
        boolean isMatching(WorldFold fold, Context context) {
            return this.fold == fold
                    && this.scale == context.getHorizontalScale()
                    && this.verticalShare == context.getVerticalShare()
                    && this.xDivisor == context.getXDivisor()
                    && this.zDivisor == context.getZDivisor()
                    && this.boxDivisors.equals(context.getBoxDivisors())
                    && this.axes.equals(context.getSlotAxes());
        }
    }

    @SuppressWarnings("unchecked")
    private volatile Entry<T>[] entries = (Entry<T>[]) EMPTY;

    public @Nullable T find(WorldFold fold, Context context) {
        for (Entry<T> entry : this.entries) {
            if (entry.isMatching(fold, context)) {
                return entry.value();
            }
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    public void clear() {
        this.entries = (Entry<T>[]) EMPTY;
    }

    public T put(WorldFold fold, Context context, T value) {
        Entry<T>[] current = this.entries;
        int kept = Math.min(current.length, CAPACITY - 1);
        Entry<T>[] next = Arrays.copyOfRange(current, current.length - kept, current.length + 1);
        next[kept] = new Entry<>(fold, context.getSlotAxes(), context.getHorizontalScale(), context.getVerticalShare(),
                context.getXDivisor(), context.getZDivisor(), context.getBoxDivisors(), value);
        this.entries = next;
        return value;
    }
}
