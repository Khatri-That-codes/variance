package com.variance.ui;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.model.VarianceRecord;
import com.variance.service.CalendarService;
import com.variance.service.ChartExportService;
import com.variance.service.VarianceService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Interactive monthly chart view with PNG export.
 */
public class ChartsView extends BorderPane {

    private static final DateTimeFormatter AXIS_DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d");
    private static final DateTimeFormatter TOOLTIP_DATE_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy");

    private final AppData appData;
    private final VarianceService varianceService;
    private final ComboBox<Branch> branchSelector = new ComboBox<>();
    private final ComboBox<ItemChoice> itemSelector = new ComboBox<>();
    private final MonthSelector monthSelector = new MonthSelector();
    private final CategoryAxis dateAxis = new CategoryAxis();
    private final NumberAxis amountAxis = new NumberAxis();
    private final LineChart<String, Number> chart = new LineChart<>(dateAxis, amountAxis);
    private final Label statusLabel = new Label();
    private final ChartExportService chartExportService = new ChartExportService();

    public ChartsView(AppData appData, VarianceService varianceService) {
        this.appData = appData;
        this.varianceService = varianceService;
        setPadding(new Insets(24));
        setTop(buildHeader());
        setCenter(chart);
        setBottom(statusLabel);

        String itemName = "All Items";
        branchSelector.setItems(FXCollections.observableArrayList(appData.getBranches()));
        if (!branchSelector.getItems().isEmpty()) {
            branchSelector.getSelectionModel().selectFirst();
        }
        itemSelector.getItems().add(new ItemChoice(null, "All items"));

        for (ItemType item : appData.getItemTypes()) {
            itemSelector.getItems().add(new ItemChoice(item.getId(), item.getName()));
        //    itemName = item.getName();
        }


        itemSelector.getSelectionModel().selectFirst();

        chart.setAnimated(false);
        chart.setCreateSymbols(true);
        chart.setTitle("Variance by day");
        chart.setLegendVisible(true);
        dateAxis.setLabel("Date");
        dateAxis.setTickLabelRotation(-35);
        amountAxis.setLabel("Variance ($)");
        amountAxis.setForceZeroInRange(true);
        amountAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return formatCurrency(BigDecimal.valueOf(value.doubleValue()));
            }

            @Override
            public Number fromString(String value) {
                return Double.parseDouble(value.replace("$", "").replace(",", ""));
            }
        });
        chart.setPrefHeight(510);

        branchSelector.valueProperty().addListener((observable, oldValue, newValue) -> refreshChart());
        itemSelector.valueProperty().addListener((observable, oldValue, newValue) -> refreshChart());
        monthSelector.monthProperty().addListener((observable, oldValue, newValue) -> refreshChart());
        refreshChart();
    }

    private VBox buildHeader() {
        Label title = new Label("Graphs");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Compare daily variance trends by branch and item.");
        subtitle.getStyleClass().add("secondary-text");
        branchSelector.setPromptText("Choose branch");
        branchSelector.setPrefWidth(200);
        itemSelector.setPrefWidth(190);
        HBox controls = new HBox(16, branchSelector, monthSelector, itemSelector);
        controls.setAlignment(Pos.CENTER_LEFT);

        Button exportCurrent = new Button("Export current graph");
        Button exportAll = new Button("Export all item graphs");
        exportCurrent.setOnAction(event -> exportCurrentChart());
        exportAll.setOnAction(event -> exportAllCharts());
        HBox actions = new HBox(10, exportCurrent, exportAll);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setPadding(new Insets(4, 0, 14, 0));
        VBox header = new VBox(10, title, subtitle, controls, actions);
        header.setPadding(new Insets(0, 0, 12, 0));
        return header;
    }

    private void refreshChart() {
        Branch branch = branchSelector.getValue();
        ItemChoice choice = itemSelector.getValue();
        YearMonth month = monthSelector.getMonth();
        if (branch == null) {
            chart.getData().clear();
            statusLabel.setText("Add a branch to view graphs.");
            return;
        }

        List<ItemType> items = appData.getItemTypes().stream()
                .filter(item -> choice == null || choice.itemId() == null
                        || item.getId().equals(choice.itemId()))
                .toList();
        TreeSet<LocalDate> dates = new TreeSet<>(
                new CalendarService().getWorkingDates(month, false));
        for (VarianceRecord record : varianceService.getRecords()) {
            if (record.getBranchId().equals(branch.getId())
                    && YearMonth.from(record.getDate()).equals(month)
                    && record.getDate().getDayOfWeek().getValue() > 5
                    && items.stream().anyMatch(item -> item.getId().equals(record.getItemId()))) {
                dates.add(record.getDate());
            }

        }

        List<XYChart.Series<String, Number>> seriesList = new ArrayList<>();
        boolean hasValues = false;
        for (ItemType item : items) {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName(item.getName());
            for (LocalDate date : dates) {
                BigDecimal value = varianceService.getEntry(branch.getId(), item.getId(), date);
                if (value.signum() != 0) {
                    hasValues = true;
                }
                series.getData().add(new XYChart.Data<>(date.format(AXIS_DATE_FORMAT), value));
            }
            seriesList.add(series);
        }
        if (!dates.isEmpty()) {
            XYChart.Series<String, Number> baseline = new XYChart.Series<>();
            baseline.setName("Zero baseline");
            dates.forEach(date -> baseline.getData().add(
                    new XYChart.Data<>(date.format(AXIS_DATE_FORMAT), BigDecimal.ZERO)));
            seriesList.add(baseline);
        }
        chart.setData(FXCollections.observableArrayList(seriesList));
        chart.setLegendVisible(items.size() > 1 || (choice != null && choice.itemId() != null));

        if( choice == null || choice.itemId() == null) {
            chart.setTitle("Variance by day at " + branch.getName() + " for all items in " + month );
        } else {
            chart.setTitle("Variance by day at " + branch.getName() + " for " + choice.name + " in " + month);
        }

        statusLabel.setText(hasValues ? "" : "No non-zero entries recorded for this selection.");
        Platform.runLater(this::installTooltips);
    }

    private void installTooltips() {
        for (XYChart.Series<String, Number> series : chart.getData()) {
            if ("Zero baseline".equals(series.getName())) {
                continue;
            }
            for (XYChart.Data<String, Number> point : series.getData()) {
                if (point.getNode() != null) {
                    LocalDate date = parseAxisDate(point.getXValue());
                    String dateText = date == null ? point.getXValue() : date.format(TOOLTIP_DATE_FORMAT);
                    Tooltip.install(point.getNode(), new Tooltip(dateText + ": "
                            + formatCurrency(BigDecimal.valueOf(point.getYValue().doubleValue()))));
                }
            }
        }
    }

    private LocalDate parseAxisDate(String label) {
        try {
            return LocalDate.parse(label + " " + monthSelector.getMonth().getYear(),
                    DateTimeFormatter.ofPattern("MMM d yyyy", Locale.US));
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    private void exportCurrentChart() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export graph as PNG");
        ItemChoice choice = itemSelector.getValue();
        String itemName = choice == null || choice.itemId() == null ? "all-items" : choice.name();
        chooser.setInitialFileName(graphFileName(itemName));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image", "*.png"));
        java.io.File selected = chooser.showSaveDialog(getScene().getWindow());
        if (selected == null) {
            return;
        }
        Path output = selected.toPath();
        if (!output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")) {
            output = output.resolveSibling(output.getFileName() + ".png");
        }
        try {
            chartExportService.exportChartAsPng(chart, output);
            statusLabel.setText("Graph exported to " + output.toAbsolutePath());
        } catch (IOException e) {
            showExportError("Could not export graph", e);
        }
    }

    private void exportAllCharts() {
        List<ItemType> items = appData.getItemTypes();
        if (items.isEmpty()) {
            statusLabel.setText("Add item types before exporting individual graphs.");
            return;
        }
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose a folder for item graphs");
        java.io.File directory = chooser.showDialog(getScene().getWindow());
        if (directory == null) {
            return;
        }

        ItemChoice previousChoice = itemSelector.getValue();
        Set<String> fileNames = new HashSet<>();
        String successMessage = null;
        try {
            for (ItemType item : items) {
                ItemChoice choice = itemSelector.getItems().stream()
                        .filter(candidate -> item.getId().equals(candidate.itemId()))
                        .findFirst()
                        .orElseThrow();
                itemSelector.setValue(choice);
                refreshChart();
                chart.applyCss();
                chart.layout();
                String fileName = graphFileName(item.getName());
                String baseName = fileName.substring(0, fileName.length() - ".png".length());
                chartExportService.exportChartAsPng(chart,
                        Path.of(directory.getAbsolutePath(),
                                uniqueFileName(baseName, fileNames) + ".png"));
            }
            successMessage = "Exported " + items.size() + " graphs to " + directory.getAbsolutePath();
        } catch (IOException e) {
            showExportError("Could not export all graphs", e);
        } finally {
            itemSelector.setValue(previousChoice);
            refreshChart();
        }
        if (successMessage != null) {
            statusLabel.setText(successMessage);
        }
    }

    private String fileName(String value) {
        String result = value.trim().replaceAll("[^A-Za-z0-9._-]+", "_");
        return result.isBlank() ? "item" : result;
    }

    private String graphFileName(String itemName) {
        return "variance-" + fileName(itemName) + "-" + monthSelector.getMonth() + ".png";
    }

    private String uniqueFileName(String name, Set<String> usedNames) {
        String candidate = name;
        int suffix = 2;
        while (!usedNames.add(candidate.toLowerCase(Locale.ROOT))) {
            candidate = name + "-" + suffix++;
        }
        return candidate;
    }

    private String formatCurrency(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }

    private void showExportError(String title, IOException exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
    }

    private record ItemChoice(String itemId, String name) {
        @Override
        public String toString() {
            return name;
        }
    }
}
