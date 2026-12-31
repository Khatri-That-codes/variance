package com.variance.ui;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.service.VarianceService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Month-by-month view of saved daily entries for a selected branch.
 */
public class HistoryView extends BorderPane {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("EEE, MMM d");

    private final AppData appData;
    private final VarianceService varianceService;
    private final ComboBox<Branch> branchSelector = new ComboBox<>();
    private final MonthSelector monthSelector = new MonthSelector();
    private final TableView<LocalDate> table = new TableView<>();
    private final Label totalLabel = new Label();
    private final Button editDayButton = new Button("Open selected day");
    private final BiConsumer<String, LocalDate> openEntry;

    public HistoryView(AppData appData, VarianceService varianceService,
                       BiConsumer<String, LocalDate> openEntry) {
        this.appData = appData;
        this.varianceService = varianceService;
        this.openEntry = openEntry;

        setPadding(new Insets(24));
        setTop(buildHeader());
        setCenter(table);
        setBottom(buildFooter());
        branchSelector.setItems(FXCollections.observableArrayList(appData.getBranches()));
        if (!branchSelector.getItems().isEmpty()) {
            branchSelector.getSelectionModel().selectFirst();
        }
        branchSelector.valueProperty().addListener((observable, oldValue, newValue) -> refresh());
        monthSelector.monthProperty().addListener((observable, oldValue, newValue) -> refresh());
        editDayButton.setDisable(true);
        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> editDayButton.setDisable(newValue == null));
        editDayButton.setOnAction(event -> {
            Branch branch = branchSelector.getValue();
            LocalDate selectedDate = table.getSelectionModel().getSelectedItem();
            if (branch != null && selectedDate != null) {
                openEntry.accept(branch.getId(), selectedDate);
            }
        });
        refresh();
    }

    private VBox buildHeader() {
        Label title = new Label("Entry history");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Review daily values and totals by branch and month.");
        subtitle.getStyleClass().add("secondary-text");
        branchSelector.setPromptText("Choose branch");
        branchSelector.setPrefWidth(220);
        HBox selectors = new HBox(18, branchSelector, monthSelector);
        selectors.setAlignment(Pos.CENTER_LEFT);
        return new VBox(12, title, subtitle, selectors);
    }

    private HBox buildFooter() {
        totalLabel.getStyleClass().add("summary-value");
        editDayButton.getStyleClass().add("primary-button");
        HBox footer = new HBox(16, totalLabel, editDayButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(totalLabel, Priority.ALWAYS);
        footer.setPadding(new Insets(16, 0, 0, 0));
        return footer;
    }

    private void refresh() {
        Branch branch = branchSelector.getValue();
        YearMonth month = monthSelector.getMonth();
        table.getItems().clear();
        table.getColumns().clear();
        if (branch == null) {
            totalLabel.setText("Add a branch to view entries.");
            return;
        }

        TableColumn<LocalDate, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().format(DATE_FORMAT)));
        dateColumn.setPrefWidth(100);
        dateColumn.setMaxWidth(100);
        dateColumn.setMinWidth(80);
        table.getColumns().add(dateColumn);

        for (ItemType item : appData.getItemTypes()) {
            TableColumn<LocalDate, String> itemColumn = new TableColumn<>(item.getName());
            itemColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatCurrency(
                    varianceService.getEntry(branch.getId(), item.getId(), cell.getValue()))));
            itemColumn.setPrefWidth(115);
            itemColumn.setMinWidth(70);
            itemColumn.setMaxWidth(120);
            table.getColumns().add(itemColumn);
        }

        TableColumn<LocalDate, String> dailyTotalColumn = new TableColumn<>("Daily Total");
        dailyTotalColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(formatCurrency(
                varianceService.getDailyTotal(branch.getId(), cell.getValue()))));
        dailyTotalColumn.setPrefWidth(130);
        table.getColumns().add(dailyTotalColumn);

        List<LocalDate> dates = month.atDay(1).datesUntil(month.atEndOfMonth().plusDays(1)).toList();
        table.setItems(FXCollections.observableArrayList(dates));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        totalLabel.setText("Monthly total: " + formatCurrency(
                varianceService.getBranchMonthlyTotal(branch.getId(), month)));
    }



    private String formatCurrency(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }
}
