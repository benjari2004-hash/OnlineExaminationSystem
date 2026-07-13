package com.exam;

import com.exam.util.FileHandler;
import com.exam.util.NavigationManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        FileHandler.initDirectories();
        NavigationManager.init(primaryStage);
        NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
    }

    public static void main(String[] args) {
        launch(args);
    }
}