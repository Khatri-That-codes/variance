package com.variance.ui;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.service.ExcelExportService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Export controls for creating an Excel workbook for a selected month/branches.
 */
public class ExportView extends VBox {

    private final AppData appData;
    private final MonthSelector monthSelector = new MonthSelector();
    private final VBox branchChoices = new VBox(8);
    private final Map<String, CheckBox> branchCheckBoxes = new HashMap<>();
    private final CheckBox selectAll = new CheckBox("Select all branches");
    private final Label statusLabel = new Label();
    private final ExcelExportService exportService = new ExcelExportService();

    public ExportView(AppData appData) {
        this.appData = appData;
        setSpacing(18);
        setPadding(new Insets(24));

        Label title = new Label("Export workbook");
        title.getStyleClass().add("page-title");
        Label description = new Label(
                "Create an Excel workbook with one sheet per branch, daily values, totals, and charts.");
        description.getStyleClass().add("secondary-text");

        selectAll.setSelected(!appData.getBranches().isEmpty());
        selectAll.setOnAction(event -> {
            branchCheckBoxes.values().forEach(checkBox -> checkBox.setSelected(selectAll.isSelected()));
            updateSelectionStatus();
        });
        appData.getBranches().forEach(branch -> addBranchCheckBox(branch));
        branchChoices.getStyleClass().add("manage-section");

        Button exportButton = new Button("Export Excel workbook (.xlsx)");
        exportButton.getStyleClass().add("primary-button");
        exportButton.setOnAction(event -> exportWorkbook());
        HBox controls = new HBox(16, monthSelector, exportButton);
        controls.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(title, description, controls, selectAll, branchChoices, statusLabel);
        updateSelectionStatus();
    }

    private void addBranchCheckBox(Branch branch) {
        CheckBox checkBox = new CheckBox(branch.getName());
        checkBox.setSelected(true);
        checkBox.selectedProperty().addListener((observable, oldValue, newValue) -> {
            updateSelectAllState();
            updateSelectionStatus();
        });
        branchCheckBoxes.put(branch.getId(), checkBox);
        branchChoices.getChildren().add(checkBox);
    }

    private void updateSelectAllState() {
        boolean allSelected = !branchCheckBoxes.isEmpty()
                && branchCheckBoxes.values().stream().allMatch(CheckBox::isSelected);
        selectAll.setSelected(allSelected);
    }

    private void updateSelectionStatus() {
        long selectedCount = branchCheckBoxes.values().stream().filter(CheckBox::isSelected).count();
        statusLabel.setText(selectedCount + " of " + branchCheckBoxes.size() + " branches selected.");
    }

    private void exportWorkbook() {
        List<Branch> selectedBranches = new ArrayList<>();
        for (Branch branch : appData.getBranches()) {
            CheckBox checkBox = branchCheckBoxes.get(branch.getId());
            if (checkBox != null && checkBox.isSelected()) {
                selectedBranches.add(branch);
            }
        }
        if (selectedBranches.isEmpty()) {
            showError("Select at least one branch to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save variance workbook");
        chooser.setInitialFileName("variance-" + monthSelector.getMonth() + ".xlsx");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel workbook", "*.xlsx"));
        java.io.File selectedFile = chooser.showSaveDialog(getScene().getWindow());
        if (selectedFile == null) {
            return;
        }
        Path outputFile = selectedFile.toPath();
        if (!outputFile.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".xlsx")) {
            outputFile = outputFile.resolveSibling(outputFile.getFileName() + ".xlsx");
        }
        try {
            exportService.exportToExcel(monthSelector.getMonth(), outputFile, appData, selectedBranches);
            statusLabel.setText("Workbook exported to " + outputFile.toAbsolutePath());
        } catch (IOException | IllegalArgumentException e) {
            showError("Could not export workbook: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Export failed");
        alert.setHeaderText("Could not create the workbook.");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
