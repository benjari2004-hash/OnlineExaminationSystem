package com.exam.controller;

import com.exam.model.Role;
import com.exam.model.User;
import com.exam.service.AuthService;
import com.exam.util.NavigationManager;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML private TextField     usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;
    @FXML private Button        loginButton;

    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        passwordField.setOnAction(e -> handleLogin());
        usernameField.setOnAction(e -> handleLogin());
    }

    @FXML
    public void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        errorLabel.setVisible(false);
        loginButton.setDisable(true);

        Task<User> task = new Task<>() {
            @Override
            protected User call() throws Exception {
                return authService.login(username, password);
            }
        };
        task.setOnSucceeded(e -> {
            loginButton.setDisable(false);
            User user = task.getValue();
            if (user.getRole() == Role.ADMIN) {
                NavigationManager.navigateTo("AdminDashboard.fxml", "Admin Dashboard");
            } else {
                NavigationManager.navigateTo("StudentDashboard.fxml", "Student Dashboard");
            }
        });
        task.setOnFailed(e -> {
            loginButton.setDisable(false);
            Throwable ex = task.getException();
            if (ex instanceof IllegalArgumentException) {
                showError(ex.getMessage());
            } else {
                showError("Connection error. Please check the database.");
                System.err.println("[Login] " + (ex != null ? ex.getMessage() : "unknown error"));
            }
        });
        Thread t = new Thread(task, "login-auth");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleRegister() {
        NavigationManager.navigateTo("Register.fxml", "Register — Student Account");
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}