package com.variance.service;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.chart.LineChart;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Scale;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Exports JavaFX line charts as high-resolution PNG images.
 */
public class ChartExportService {

    public void exportChartAsPng(LineChart<String, Number> chart, Path outputFile) throws IOException {
        if (chart.getWidth() <= 0 || chart.getHeight() <= 0) {
            throw new IOException("The chart must be visible before it can be exported.");
        }
        SnapshotParameters parameters = new SnapshotParameters();
        parameters.setTransform(new Scale(2, 2));
        WritableImage snapshot = chart.snapshot(parameters, null);
        BufferedImage image = SwingFXUtils.fromFXImage(snapshot, null);
        Path parent = outputFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (!ImageIO.write(image, "png", outputFile.toFile())) {
            throw new IOException("No PNG image writer is available.");
        }
    }
}
