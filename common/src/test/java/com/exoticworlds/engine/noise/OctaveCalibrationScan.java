package com.exoticworlds.engine.noise;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.exoticworlds.engine.noise.periodic.LapFloor;

class OctaveCalibrationScan {
    private static final int DEGENERATE_SEEDS = 2048;
    private static final int CYLINDER_SEEDS = 1024;
    private static final int VERTICAL_SEEDS = 512;

    private static final Path REPORT = Path.of(System.getProperty("toroidal.reports", "build/reports"))
            .resolve("scan").resolve("octave-calibration.txt");

    @Test
    void measuresTheOctaveTables() throws IOException {
        OctaveCalibration calibration = new OctaveCalibration();
        List<Consumer<StringBuilder>> sections = List.of(
                out -> calibration.appendDegenerateCalibration(out, LapFloor.FOUR_CELLS, DEGENERATE_SEEDS),
                out -> calibration.appendDegenerateCalibration(out, LapFloor.TWO_CELLS, DEGENERATE_SEEDS),
                out -> calibration.appendMeanSpreadCalibration(out, LapFloor.FOUR_CELLS),
                out -> calibration.appendMeanSpreadCalibration(out, LapFloor.TWO_CELLS),
                calibration::appendRectangularCalibration,
                out -> calibration.appendCylinderCalibration(out, CYLINDER_SEEDS),
                out -> calibration.appendVerticalCalibration(out, LapFloor.FOUR_CELLS, VERTICAL_SEEDS),
                out -> calibration.appendVerticalCalibration(out, LapFloor.TWO_CELLS, VERTICAL_SEEDS),
                BlendedFoldCalibration::append);
        StringBuilder report = new StringBuilder();
        sections.forEach(section -> section.accept(report));
        Files.createDirectories(REPORT.getParent());
        Files.writeString(REPORT, report);
    }
}
