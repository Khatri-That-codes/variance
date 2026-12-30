package com.variance;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import com.variance.model.AppData;
import com.variance.service.StorageService;
import com.variance.ui.MainController;

import java.io.IOException;
import java.nio.file.Path;

public class VarianceApp extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        StorageService storageService = new StorageService(
                Path.of(System.getProperty("user.home"), ".variance-app", "variance-data.json"));
        AppData appData;
        try {
            appData = storageService.loadData(AppData.class);
        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Could not load data");
            alert.setHeaderText("Variance cannot open its saved data.");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            throw e;
        }
        if (appData == null) {
            appData = new AppData();
        }

        MainController controller = new MainController(appData, storageService);
        Scene scene = new Scene(controller.getRoot(), 1080, 720);
        var stylesheet = getClass().getResource("/styles/app.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }

        primaryStage.setMinWidth(820);
        primaryStage.setMinHeight(560);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Variance Tracker");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}