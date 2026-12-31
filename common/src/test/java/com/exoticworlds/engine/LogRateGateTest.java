package com.exoticworlds.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class LogRateGateTest {
    @Test
    void theFirstCallPasses() {
        assertTrue(new LogRateGate().tryPass());
    }

    @Test
    void aBurstPassesExactlyOnce() {
        LogRateGate gate = new LogRateGate();
        int passes = 0;
        for (int call = 0; call < 1000; call++) {
            if (gate.tryPass()) {
                passes++;
            }
        }

        assertEquals(1, passes);
    }

    @Test
    void theGateReopensAfterTheInterval() {
        AtomicLong nanos = new AtomicLong();
        LogRateGate gate = new LogRateGate(nanos::get);
        assertTrue(gate.tryPass());

        nanos.set(TimeUnit.SECONDS.toNanos(1) - 1);
        assertFalse(gate.tryPass());

        nanos.set(TimeUnit.SECONDS.toNanos(1));
        assertTrue(gate.tryPass());
    }
}
