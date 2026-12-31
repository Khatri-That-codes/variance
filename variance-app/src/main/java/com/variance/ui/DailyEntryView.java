package com.variance.ui;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.service.CalendarService;
import com.variance.service.VarianceService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Daily variance-entry screen with live totals and explicit save feedback.
 */
public class DailyEntryView extends BorderPane {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private final AppData appData;
    private final VarianceService varianceService;
    private final SaveHandler saveHandler;
    private final CalendarService calendarService = new CalendarService();
    private final ComboBox<Branch> branchSelector = new ComboBox<>();
    private final DatePicker datePicker = new DatePicker();
    private final CheckBox includeWeekends = new CheckBox("Include weekends");
    private final GridPane entryRows = new GridPane();
    private final Label monthLabel = new Label();
    private final Label dailyTotalLabel = new Label("$0.00");
    private final Label monthlyTotalLabel = new Label("$0.00");
    private final Label statusLabel = new Label();
    private final Map<String, TextField> amountFields = new HashMap<>();
    private boolean dirty;
    private boolean changingSelection;
    private Branch displayedBranch;
    private LocalDate displayedDate;

    public DailyEntryView(AppData appData, VarianceService varianceService,
                          SaveHandler saveHandler, Runnable openManageView) {
        this(appData, varianceService, saveHandler, openManageView, null, null);
    }

    public DailyEntryView(AppData appData, VarianceService varianceService,
                          SaveHandler saveHandler, Runnable openManageView,
                          String initialBranchId, LocalDate initialDate) {
        this.appData = appData;
        this.varianceService = varianceService;
        this.saveHandler = saveHandler;

        setPadding(new Insets(24));
        setTop(buildHeader());
        setCenter(buildEntries(openManageView));
        setBottom(buildSummary());

        branchSelector.setItems(FXCollections.observableArrayList(appData.getBranches()));
        Branch selectedBranch = branchSelector.getItems().stream()
                .filter(branch -> branch.getId().equals(initialBranchId))
                .findFirst()
                .orElse(null);
        if (selectedBranch != null) {
            branchSelector.getSelectionModel().select(selectedBranch);
        } else if (!branchSelector.getItems().isEmpty()) {
            branchSelector.getSelectionModel().selectFirst();
        }
        LocalDate dateToShow = initialDate == null ? LocalDate.now() : initialDate;
        if (initialDate != null && dateToShow.getDayOfWeek().getValue() > 5) {
            includeWeekends.setSelected(true);
        } else if (initialDate == null && dateToShow.getDayOfWeek().getValue() > 5) {
            dateToShow = calendarService.getPreviousWorkingDay(dateToShow, false);
        }
        datePicker.setValue(dateToShow);

        branchSelector.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (changingSelection) {
                return;
            }
            if (!saveCurrentDraft()) {
                changingSelection = true;
                branchSelector.setValue(oldValue);
                changingSelection = false;
                return;
            }
            refreshEntries();
        });
        datePicker.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (changingSelection) {
                return;
            }
            if (!saveCurrentDraft()) {
                changingSelection = true;
                datePicker.setValue(displayedDate);
                changingSelection = false;
                return;
            }
            if (!includeWeekends.isSelected() && newValue != null
                    && newValue.getDayOfWeek().getValue() > 5) {
                changingSelection = true;
                datePicker.setValue(calendarService.getNextWorkingDay(newValue, false));
                changingSelection = false;
            }
            refreshEntries();
        });
        includeWeekends.selectedProperty().addListener((observable, oldValue, newValue) -> {
            LocalDate selectedDate = datePicker.getValue();
            if (!newValue && selectedDate != null && selectedDate.getDayOfWeek().getValue() > 5) {
                if (!saveCurrentDraft()) {
                    includeWeekends.setSelected(oldValue);
                    return;
                }
                changingSelection = true;
                datePicker.setValue(calendarService.getNextWorkingDay(selectedDate, false));
                changingSelection = false;
                refreshEntries();
            }
        });
        refreshEntries();
    }

    private Node buildHeader() {
        Label title = new Label("Daily entry");
        title.getStyleClass().add("page-title");
        monthLabel.getStyleClass().add("secondary-text");

        Button previousButton = new Button("‹ Previous");
        previousButton.setOnAction(event -> stepDate(false));
        Button nextButton = new Button("Next ›");
        nextButton.setOnAction(event -> stepDate(true));
        branchSelector.setPromptText("Choose branch");
        branchSelector.setPrefWidth(190);

        HBox selectors = new HBox(10, branchSelector, previousButton, datePicker, nextButton, includeWeekends);
        selectors.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(12, title, monthLabel, selectors);
        header.setPadding(new Insets(0, 0, 22, 0));
        return header;
    }

    private Node buildEntries(Runnable openManageView) {
        entryRows.setPadding(new Insets(8, 0, 16, 16));
        entryRows.setHgap(8);
        entryRows.setVgap(10);
        ColumnConstraints nameColumn = new ColumnConstraints();
        nameColumn.setMinWidth(0);
        nameColumn.setMaxWidth(360);
        ColumnConstraints amountColumn = new ColumnConstraints();
        amountColumn.setMinWidth(140);
        amountColumn.setPrefWidth(140);
        entryRows.getColumnConstraints().setAll(nameColumn, amountColumn);
        ScrollPane scrollPane = new ScrollPane(entryRows);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Button manageButton = new Button("Manage branches and items");
        manageButton.setOnAction(event -> {
            if (saveCurrentDraft()) {
                openManageView.run();
            }
        });
        VBox container = new VBox(12, scrollPane, manageButton);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        return container;
    }

    private Node buildSummary() {
        Label dailyTitle = new Label("Selected day");
        Label monthlyTitle = new Label("Month total");
        dailyTitle.getStyleClass().add("summary-title");
        monthlyTitle.getStyleClass().add("summary-title");
        dailyTotalLabel.getStyleClass().add("summary-value");
        monthlyTotalLabel.getStyleClass().add("summary-value");

        VBox dailyCard = new VBox(4, dailyTitle, dailyTotalLabel);
        VBox monthlyCard = new VBox(4, monthlyTitle, monthlyTotalLabel);
        dailyCard.getStyleClass().add("summary-card");
        monthlyCard.getStyleClass().add("summary-card");
        HBox totals = new HBox(12, dailyCard, monthlyCard);
        totals.setAlignment(Pos.CENTER_LEFT);

        Button saveButton = new Button("Save entries");
        saveButton.getStyleClass().add("primary-button");
        saveButton.setOnAction(event -> saveEntries());
        HBox footer = new HBox(16, statusLabel, saveButton);
        footer.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        VBox summary = new VBox(14, totals, footer);
        summary.setPadding(new Insets(18, 0, 0, 0));
        return summary;
    }

    private void stepDate(boolean forward) {
        LocalDate current = datePicker.getValue();
        if (current == null) {
            current = LocalDate.now();
        }
        LocalDate next = forward
                ? calendarService.getNextWorkingDay(current, includeWeekends.isSelected())
                : calendarService.getPreviousWorkingDay(current, includeWeekends.isSelected());
        datePicker.setValue(next);
    }

    private void refreshEntries() {
        LocalDate selectedDate = datePicker.getValue();
        if (selectedDate != null) {
            monthLabel.setText(YearMonth.from(selectedDate).format(MONTH_FORMAT));
        }

        amountFields.clear();
        entryRows.getChildren().clear();
        Branch branch = branchSelector.getValue();
        if (branch == null) {
            entryRows.getChildren().add(new Label("Add a branch and item types to start recording variances."));
            displayedBranch = null;
            displayedDate = selectedDate;
            refreshTotals();
            return;
        }
        if (selectedDate == null) {
            entryRows.getChildren().add(new Label("Choose a date to enter variances."));
            displayedBranch = branch;
            displayedDate = null;
            refreshTotals();
            return;
        }

        List<ItemType> activeItems = appData.getItemTypes().stream()
                .filter(ItemType::isActive)
                .toList();
        if (activeItems.isEmpty()) {
            entryRows.getChildren().add(new Label("No active item types. Add items in Manage Data to get started."));
            displayedBranch = branch;
            displayedDate = selectedDate;
            refreshTotals();
            return;
        }

        int rowIndex = 0;
        for (ItemType item : activeItems) {


            TextField amountField = new TextField(
                    varianceService.getEntry(branch.getId(), item.getId(), selectedDate).toPlainString());
            amountField.setPromptText("0.00");
            amountField.setPrefColumnCount(12);
            amountField.textProperty().addListener((observable, oldValue, newValue) -> {
                dirty = true;
                statusLabel.setText("Unsaved changes");
                refreshTotals();
            });
            amountField.setOnAction(event -> focusNextItem(item));

            Label itemName = new Label(item.getName());
            itemName.getStyleClass().add("item-name");
            itemName.setWrapText(true);
            itemName.setMaxWidth(Double.MAX_VALUE);
            entryRows.add(itemName, 0, rowIndex);
            entryRows.add(amountField, 1, rowIndex);
            rowIndex++;
            amountFields.put(item.getId(), amountField);
        }
        displayedBranch = branch;
        displayedDate = selectedDate;
        refreshTotals();
    }

    private void focusNextItem(ItemType currentItem) {
        List<ItemType> activeItems = appData.getItemTypes().stream()
                .filter(ItemType::isActive)
                .toList();
        int index = activeItems.indexOf(currentItem);
        if (index >= 0 && index + 1 < activeItems.size()) {
            amountFields.get(activeItems.get(index + 1).getId()).requestFocus();
        }
    }

    private void refreshTotals() {
        Branch branch = branchSelector.getValue();
        LocalDate selectedDate = datePicker.getValue();
        if (branch == null || selectedDate == null) {
            dailyTotalLabel.setText("$0.00");
            monthlyTotalLabel.setText("$0.00");
            return;
        }

        BigDecimal dailyTotal = varianceService.getDailyTotal(branch.getId(), selectedDate);
        BigDecimal monthlyTotal = varianceService.getBranchMonthlyTotal(
                branch.getId(), YearMonth.from(selectedDate));
        boolean invalidInput = false;
        for (Map.Entry<String, TextField> entry : amountFields.entrySet()) {
            BigDecimal enteredAmount = parseAmount(entry.getValue().getText());
            if (enteredAmount == null) {
                invalidInput = true;
                break;
            }
            BigDecimal savedAmount = varianceService.getEntry(branch.getId(), entry.getKey(), selectedDate);
            dailyTotal = dailyTotal.subtract(savedAmount).add(enteredAmount);
            monthlyTotal = monthlyTotal.subtract(savedAmount).add(enteredAmount);
        }

        if (invalidInput) {
            dailyTotalLabel.setText("—");
            monthlyTotalLabel.setText("—");
            statusLabel.setText("Enter valid decimal amounts to update totals.");
            return;
        }
        dailyTotalLabel.setText(formatCurrency(dailyTotal));
        monthlyTotalLabel.setText(formatCurrency(monthlyTotal));
        statusLabel.setText(dirty ? "Unsaved changes" : "");
    }

    private void saveEntries() {
        Branch branch = branchSelector.getValue();
        LocalDate selectedDate = datePicker.getValue();
        if (branch == null || selectedDate == null) {
            statusLabel.setText("Choose a branch and date before saving.");
            return;
        }

        if (saveCurrentDraft()) {
            refreshTotals();
            statusLabel.setText("Saved");
        }
    }

    public boolean savePendingChanges() {
        boolean saved = saveCurrentDraft();
        if (saved) {
            refreshTotals();
        }
        return saved;
    }

    private boolean saveCurrentDraft() {
        if (!dirty) {
            return true;
        }
        if (displayedBranch == null || displayedDate == null) {
            statusLabel.setText("Choose a branch and date before saving.");
            return false;
        }

        Map<String, BigDecimal> amounts = new HashMap<>();
        for (Map.Entry<String, TextField> entry : amountFields.entrySet()) {
            BigDecimal amount = parseAmount(entry.getValue().getText());
            if (amount == null) {
                statusLabel.setText("Enter valid decimal amounts before saving.");
                entry.getValue().requestFocus();
                return false;
            }
            amounts.put(entry.getKey(), amount);
        }

        amounts.forEach((itemId, amount) ->
                varianceService.setEntry(displayedBranch.getId(), itemId, displayedDate, amount));
        if (!saveHandler.save()) {
            statusLabel.setText("Save failed; changes have not been written to disk.");
            return false;
        }
        dirty = false;
        statusLabel.setText("Saved");
        return true;
    }

    private BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatCurrency(BigDecimal amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return format.format(amount);
    }
}
