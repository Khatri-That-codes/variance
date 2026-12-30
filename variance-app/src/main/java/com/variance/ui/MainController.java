package com.variance.ui;

import com.variance.model.AppData;
import com.variance.service.StorageService;
import com.variance.service.VarianceService;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import java.io.IOException;

/**
 * Application shell and navigation between the implemented screens.
 */
public class MainController {

    private final BorderPane root = new BorderPane();
    private final AppData appData;
    private final StorageService storageService;
    private final VarianceService varianceService;
    private DailyEntryView dailyEntryView;
    private Button dailyEntryButton;
    private Button historyButton;
    private Button chartsButton;
    private Button exportButton;
    private Button manageDataButton;

    public MainController(AppData appData, StorageService storageService) {
        this.appData = appData;
        this.storageService = storageService;
        this.varianceService = new VarianceService(appData.getEntries());
        root.setLeft(buildNavigation());
        if (appData.getBranches().isEmpty() || appData.getItemTypes().isEmpty()) {
            showManageView();
        } else {
            showDailyEntryView();
        }
    }

    public BorderPane getRoot() {
        return root;
    }

    public void showDailyEntryView() {
        showDailyEntryView(null, null);
    }

    private void showDailyEntryView(String branchId, java.time.LocalDate date) {
        if (!savePendingEntry()) {
            return;
        }
        selectNavigation(dailyEntryButton);
        dailyEntryView = new DailyEntryView(appData, varianceService, this::saveData,
                this::showManageView, branchId, date);
        root.setCenter(dailyEntryView);
    }

    public void showManageView() {
        if (!savePendingEntry()) {
            return;
        }
        selectNavigation(manageDataButton);
        ScrollPane scrollPane = new ScrollPane(
                new ManageView(appData, varianceService, this::saveData));
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setCenter(scrollPane);
    }

    public void showHistoryView() {
        if (!savePendingEntry()) {
            return;
        }
        selectNavigation(historyButton);
        root.setCenter(new HistoryView(appData, varianceService, this::showDailyEntryView));
    }

    public void showChartsView() {
        if (!savePendingEntry()) {
            return;
        }
        selectNavigation(chartsButton);
        root.setCenter(new ChartsView(appData, varianceService));
    }

    public void showExportView() {
        if (!savePendingEntry()) {
            return;
        }
        selectNavigation(exportButton);
        ScrollPane scrollPane = new ScrollPane(new ExportView(appData));
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.setCenter(scrollPane);
    }

    private boolean savePendingEntry() {
        return dailyEntryView == null || dailyEntryView.savePendingChanges();
    }

    private VBox buildNavigation() {
        Label brand = new Label("VARIANCE");
        brand.getStyleClass().add("brand");
        dailyEntryButton = navigationButton("Daily entry", this::showDailyEntryView);
        historyButton = navigationButton("History", this::showHistoryView);
        chartsButton = navigationButton("Graphs", this::showChartsView);
        exportButton = navigationButton("Export", this::showExportView);
        manageDataButton = navigationButton("Manage data", this::showManageView);

        VBox navigation = new VBox(10, brand, dailyEntryButton, historyButton,
                chartsButton, exportButton, manageDataButton);
        navigation.setPadding(new Insets(24, 14, 24, 14));
        navigation.setPrefWidth(205);
        navigation.getStyleClass().add("sidebar");
        return navigation;
    }

    private Button navigationButton(String text, Runnable action) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("navigation-button");
        button.setOnAction(event -> action.run());
        return button;
    }

    private void selectNavigation(Button selected) {
        if (dailyEntryButton != null) {
            dailyEntryButton.getStyleClass().remove("selected");
        }
        if (historyButton != null) {
            historyButton.getStyleClass().remove("selected");
        }
        if (chartsButton != null) {
            chartsButton.getStyleClass().remove("selected");
        }
        if (exportButton != null) {
            exportButton.getStyleClass().remove("selected");
        }
        if (manageDataButton != null) {
            manageDataButton.getStyleClass().remove("selected");
        }
        if (selected != null && !selected.getStyleClass().contains("selected")) {
            selected.getStyleClass().add("selected");
        }
    }

    private boolean saveData() {
        try {
            storageService.saveData(appData);
            return true;
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Could not save data");
            alert.setHeaderText("Your changes are still available in this session.");
            alert.setContentText("The data file could not be written: " + e.getMessage());
            alert.showAndWait();
            return false;
        }
    }
}
