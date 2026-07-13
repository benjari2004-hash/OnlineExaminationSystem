package com.exam.controller;

import com.exam.service.AuthService;
import com.exam.util.NavigationManager;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.Duration;

public class RegisterController {

    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label         messageLabel;

    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        messageLabel.setVisible(false);
        usernameField.setOnAction(e -> handleRegister());
        passwordField.setOnAction(e -> handleRegister());
        confirmPasswordField.setOnAction(e -> handleRegister());
    }

    @FXML
    public void handleRegister() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirm  = confirmPasswordField.getText();

        if (username.isEmpty()) {
            showMessage("Username cannot be empty.", true);
            return;
        }
        if (password.isEmpty()) {
            showMessage("Password cannot be empty.", true);
            return;
        }
        if (confirm.isEmpty()) {
            showMessage("Please confirm your password.", true);
            return;
        }
        if (!password.equals(confirm)) {
            showMessage("Passwords do not match.", true);
            return;
        }

        try {
            authService.registerStudent(username, password);
            showMessage("Account created! Redirecting to login...", false);
            PauseTransition pause = new PauseTransition(Duration.seconds(1.5));
            pause.setOnFinished(e ->
                NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login"));
            pause.play();
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), true);
        } catch (Exception e) {
            showMessage("Registration failed: " + e.getMessage(), true);
        }
    }

    @FXML
    public void handleBack() {
        NavigationManager.navigateTo("Login.fxml", "Online Examination System — Login");
    }

    private void showMessage(String msg, boolean isError) {
        messageLabel.setStyle(isError
            ? "-fx-text-fill: #e74c3c;"
            : "-fx-text-fill: #27ae60;");
        messageLabel.setText(msg);
        messageLabel.setVisible(true);
    }
}
