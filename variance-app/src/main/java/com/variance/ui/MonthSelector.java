package com.variance.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public class MonthSelector extends HBox {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy");
    private final Label monthLabel = new Label();
    private final ObjectProperty<YearMonth> month = new SimpleObjectProperty<>(YearMonth.now());

    public MonthSelector() {
        Button previous = new Button("‹");
        Button next = new Button("›");
        previous.setAccessibleText("Previous month");
        next.setAccessibleText("Next month");
        previous.setOnAction(event -> setMonth(getMonth().minusMonths(1)));
        next.setOnAction(event -> setMonth(getMonth().plusMonths(1)));
        monthLabel.getStyleClass().add("month-label");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(10);
        getChildren().addAll(previous, monthLabel, next);
        month.addListener((observable, oldValue, newValue) -> updateLabel());
        updateLabel();
    }

    public YearMonth getMonth() {
        return month.get();
    }

    public void setMonth(YearMonth month) {
        this.month.set(month);
    }

    public ObjectProperty<YearMonth> monthProperty() {
        return month;
    }

    private void updateLabel() {
        monthLabel.setText(getMonth().format(FORMAT));
    }
}
