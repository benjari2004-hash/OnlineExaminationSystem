package com.exam.util;

import com.exam.model.Exam;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class NavigationManager {

    private static Stage primaryStage;
    private static Exam  pendingExam;

    private NavigationManager() {}

    public static void setPendingExam(Exam exam) { pendingExam = exam; }
    public static Exam getPendingExam()          {
        Exam e = pendingExam;
        pendingExam = null;
        return e;
    }

    public static void init(Stage stage) {
        primaryStage = stage;
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(600);
    }

    public static void navigateTo(String fxmlFile, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    NavigationManager.class.getResource("/fxml/" + fxmlFile));
            Parent root = loader.load();
            Scene scene = new Scene(root);
            URL cssUrl = NavigationManager.class.getResource("/css/style.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }
            primaryStage.setScene(scene);
            primaryStage.setTitle(title);
            primaryStage.show();
        } catch (IOException e) {
            throw new RuntimeException("Cannot load FXML: " + fxmlFile, e);
        }
    }

    public static Stage getStage() {
        return primaryStage;
    }
}