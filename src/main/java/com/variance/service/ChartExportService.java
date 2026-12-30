package com.variance.service;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.image.WritableImage;
import javafx.scene.transform.Transform;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

/**
 * Service handling high-resolution chart exports for JavaFX LineCharts.
 */
public class ChartExportService {

    /**
     * Exports a JavaFX LineChart to a PNG file at high resolution.
     *
     * @param lineChart The JavaFX LineChart to export.
     * @param outputFile The target PNG file.
     * @throws IOException if the PNG file fails to write.
     */
    public void exportChartAsPng(LineChart<String, Number> lineChart, File outputFile) throws IOException {
        double scale = 2.0; // 2x scaling for high DPI

        WritableImage snapshot = new WritableImage((int) (lineChart.getWidth() * scale), (int) (lineChart.getHeight() * scale));

        // Scale the scene and take a snapshot
        lineChart.getTransforms().add(Transform.scale(scale, scale));
        snapshot = lineChart.snapshot(null, snapshot);
        lineChart.getTransforms().clear();

        // Write the image to file
        ImageIO.write(SwingFXUtils.fromFXImage(snapshot, null), "png", outputFile);
    }

    /**
     * Batch exports multiple charts into a folder, each chart to a PNG file.
     *
     * @param charts Array of LineCharts to export.
     * @param outputDirectory Target directory for exported PNG files.
     * @throws IOException if any PNG file fails to write.
     */
    public void batchExportCharts(LineChart<String, Number>[] charts, File outputDirectory) throws IOException {
        for (int i = 0; i < charts.length; i++) {
            File outputFile = new File(outputDirectory, "chart-" + (i + 1) + ".png");
            exportChartAsPng(charts[i], outputFile);
        }
    }
}