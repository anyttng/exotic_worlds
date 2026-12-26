package com.exoticworlds.engine.noise;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NetherColumnProbeScan {
    private static final Path REPORT = Path.of(System.getProperty("toroidal.reports", "build/reports"))
            .resolve("scan").resolve("nether-column-probe.txt");

    @BeforeAll
    static void bootstrapVanilla() {
        NetherColumnProbeTest.bootstrapVanilla();
    }

    @Test
    void measuresEveryWorldSize() {
        new NetherColumnProbeTest().measure(NetherColumnProbeTest.SIZES, REPORT);
    }
}
