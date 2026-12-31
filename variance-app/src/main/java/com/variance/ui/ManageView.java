package com.variance.ui;

import com.variance.model.AppData;
import com.variance.model.Branch;
import com.variance.model.ItemType;
import com.variance.service.VarianceService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Alert;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.Locale;
import java.util.UUID;

/**
 * Screen for maintaining branches and item types.
 */
public class ManageView extends VBox {

    private final AppData appData;
    private final VarianceService varianceService;
    private final SaveHandler saveHandler;
    private final VBox branchRows = new VBox(8);
    private final VBox itemRows = new VBox(8);
    private final Label statusLabel = new Label();

    public ManageView(AppData appData, VarianceService varianceService, SaveHandler saveHandler) {
        this.appData = appData;
        this.varianceService = varianceService;
        this.saveHandler = saveHandler;

        setSpacing(18);
        setPadding(new Insets(24));
        Label title = new Label("Manage data");
        title.getStyleClass().add("page-title");
        Label description = new Label("Configure the branches and item categories used for daily entry.");
        description.getStyleClass().add("secondary-text");
        Button resetButton = new Button("Reset data");
        resetButton.setAlignment(Pos.CENTER_RIGHT);
        resetButton.setOnAction(event -> resetData());
        HBox footer = new HBox(12, resetButton, statusLabel);
        footer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        getChildren().addAll(title, description, buildSection("Branches", true, branchRows),
                buildSection("Item types", false, itemRows), footer);
        renderRows();
    }

    private Node buildSection(String title, boolean branches, VBox rows) {
        Label sectionTitle = new Label(title);
        sectionTitle.getStyleClass().add("section-title");
        TextField newNameField = new TextField();
        newNameField.setPromptText(branches ? "New branch name" : "New item type");
        Button addButton = new Button("Add");
        addButton.getStyleClass().add("primary-button");
        addButton.setOnAction(event -> addEntry(branches, newNameField));
        HBox addRow = new HBox(8, newNameField, addButton);
        addRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(newNameField, Priority.ALWAYS);
        VBox section = new VBox(10, sectionTitle, addRow, rows);
        section.getStyleClass().add("manage-section");
        return section;
    }

    private void addEntry(boolean branch, TextField nameField) {
        String name = normalizeName(nameField.getText());
        if (name.isEmpty()) {
            showStatus("Enter a name before adding.");
            return;
        }
        if (hasDuplicateName(name, null, branch)) {
            showStatus("That name is already in use.");
            return;
        }
        if (branch) {
            appData.getBranches().add(new Branch(UUID.randomUUID().toString(), name));
        } else {
            appData.getItemTypes().add(new ItemType(UUID.randomUUID().toString(), name, true));
        }
        nameField.clear();
        persistAndRender();
    }

    private void renderRows() {
        branchRows.getChildren().clear();
        for (Branch branch : appData.getBranches()) {
            TextField nameField = new TextField(branch.getName());
            Button renameButton = new Button("Rename");
            Button removeButton = new Button("Remove");
            renameButton.setOnAction(event -> renameBranch(branch, nameField));
            removeButton.setOnAction(event -> {
                if (!confirmRemoval("Remove branch",
                        "This also permanently deletes all variance history for " + branch.getName() + ".")) {
                    return;
                }
                appData.getBranches().remove(branch);
                varianceService.removeEntriesForBranch(branch.getId());
                persistAndRender();
            });
            branchRows.getChildren().add(makeRow(nameField, renameButton, removeButton));
        }

        itemRows.getChildren().clear();
        for (ItemType item : appData.getItemTypes()) {
            TextField nameField = new TextField(item.getName());
            CheckBox active = new CheckBox("Active");
            active.setSelected(item.isActive());
            active.selectedProperty().addListener((observable, oldValue, newValue) -> {
                item.setActive(newValue);
                persistAndRender();
            });
            Button renameButton = new Button("Rename");
            Button removeButton = new Button("Remove");
            renameButton.setOnAction(event -> renameItem(item, nameField));
            removeButton.setOnAction(event -> {
                if (!confirmRemoval("Remove item type",
                        "This also permanently deletes all variance history for " + item.getName() + ".")) {
                    return;
                }
                appData.getItemTypes().remove(item);
                varianceService.removeEntriesForItem(item.getId());
                persistAndRender();
            });
            itemRows.getChildren().add(makeRow(nameField, active, renameButton, removeButton));
        }
    }

    private HBox makeRow(TextField nameField, Node... controls) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(nameField, Priority.ALWAYS);
        row.getChildren().add(nameField);
        row.getChildren().addAll(controls);
        return row;
    }

    private void renameBranch(Branch branch, TextField nameField) {
        String name = normalizeName(nameField.getText());
        if (!isValidRename(name, branch.getId(), true)) {
            return;
        }
        branch.setName(name);
        persistAndRender();
    }

    private void renameItem(ItemType item, TextField nameField) {
        String name = normalizeName(nameField.getText());
        if (!isValidRename(name, item.getId(), false)) {
            return;
        }
        item.setName(name);
        persistAndRender();
    }

    private boolean isValidRename(String name, String currentId, boolean branch) {
        if (name.isEmpty()) {
            showStatus("Names cannot be blank.");
            return false;
        }
        if (hasDuplicateName(name, currentId, branch)) {
            showStatus("That name is already in use.");
            return false;
        }
        return true;
    }

    private boolean hasDuplicateName(String name, String exceptId, boolean branches) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return branches
                ? appData.getBranches().stream().anyMatch(branch ->
                !branch.getId().equals(exceptId) && branch.getName().toLowerCase(Locale.ROOT).equals(normalized))
                : appData.getItemTypes().stream().anyMatch(item ->
                !item.getId().equals(exceptId) && item.getName().toLowerCase(Locale.ROOT).equals(normalized));
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }

    private boolean confirmRemoval(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void resetData() {
        ButtonType clearEntries = new ButtonType("Clear entries", ButtonBar.ButtonData.OK_DONE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "This permanently clears all variance entries. Branches and item types will be kept.",
                clearEntries, ButtonType.CANCEL);
        alert.setTitle("Reset data");
        alert.setHeaderText("Clear all variance entries?");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != clearEntries) {
            return;
        }

        varianceService.clearEntries();
        if (saveHandler.save()) {
            showStatus("All variance entries have been cleared.");
        } else {
            showStatus("Could not save the reset; entries were cleared for this session.");
        }
    }

    private void persistAndRender() {
        if (saveHandler.save()) {
            showStatus("Changes saved.");
        } else {
            showStatus("Save failed; changes have not been written to disk.");
        }
        renderRows();
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
    }
}
