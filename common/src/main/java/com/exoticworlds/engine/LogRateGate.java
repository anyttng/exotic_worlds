package com.exoticworlds.engine;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public final class LogRateGate {
    private static final long INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(1);

    private final LongSupplier nanoClock;
    private final AtomicLong lastPassNanos;

    public LogRateGate() {
        this(System::nanoTime);
    }

    LogRateGate(LongSupplier nanoClock) {
        this.nanoClock = nanoClock;
        this.lastPassNanos = new AtomicLong(nanoClock.getAsLong() - INTERVAL_NANOS);
    }

    public boolean tryPass() {
        long now = this.nanoClock.getAsLong();
        long prev = lastPassNanos.get();
        return now - prev >= INTERVAL_NANOS && lastPassNanos.compareAndSet(prev, now);
    }
}
